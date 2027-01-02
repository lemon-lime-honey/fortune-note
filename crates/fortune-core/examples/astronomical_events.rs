//! Universal Vedic Mundane Astronomical Event Generator & Chart Engine.

mod mundane;

use std::env;
use vedaksha::ephem::julian::calendar_to_jd;

use mundane::exporters::write_export_bundle;
use mundane::features::build_exported_event;
use mundane::solver::find_astronomical_events;
use mundane::{ExportedEvent, MundaneExportPayload, DEFAULT_LAT, DEFAULT_LON};

struct MundaneCliOptions {
    start_ymd: (i32, u32, u32),
    end_ymd: (i32, u32, u32),
    lat: f64,
    lon: f64,
    loc_name: String,
    export_dir: Option<String>,
    show_help: bool,
}

fn parse_ymd(s: &str) -> Option<(i32, u32, u32)> {
    let parts: Vec<&str> = s.split('-').collect();
    if parts.len() != 3 {
        return None;
    }
    Some((parts[0].parse().ok()?, parts[1].parse().ok()?, parts[2].parse().ok()?))
}

fn parse_cli_options(args: &[String]) -> MundaneCliOptions {
    let mut opts = MundaneCliOptions {
        start_ymd: (2026, 9, 24),
        end_ymd: (2027, 4, 20),
        lat: DEFAULT_LAT,
        lon: DEFAULT_LON,
        loc_name: "Seoul".to_string(),
        export_dir: None,
        show_help: false,
    };

    let mut i = 1;
    let mut positional_count = 0;
    while i < args.len() {
        let arg = args[i].as_str();
        match arg {
            "--lat" if i + 1 < args.len() => {
                opts.lat = args[i + 1].parse().unwrap_or(DEFAULT_LAT);
                opts.loc_name = format!("Lat {:.2}", opts.lat);
                i += 2;
            }
            "--lon" if i + 1 < args.len() => {
                opts.lon = args[i + 1].parse().unwrap_or(DEFAULT_LON);
                i += 2;
            }
            "--export" | "-o" if i + 1 < args.len() => {
                opts.export_dir = Some(args[i + 1].clone());
                i += 2;
            }
            "--help" | "-h" => {
                opts.show_help = true;
                return opts;
            }
            _ if !arg.starts_with("--") => {
                if let Some(parsed) = parse_ymd(arg) {
                    if positional_count == 0 {
                        opts.start_ymd = parsed;
                    } else if positional_count == 1 {
                        opts.end_ymd = parsed;
                    }
                }
                positional_count += 1;
                i += 1;
            }
            _ => i += 1,
        }
    }
    opts
}

fn print_methodology_banner(opts: &MundaneCliOptions) {
    println!("================================================================================");
    println!("  VEDIC MUNDANE ASTRONOMICAL EVENT ENGINE");
    println!(
        "  Target Interval: {:04}-{:02}-{:02} ~ {:04}-{:02}-{:02} (Location: {}, Lat {:.4}, Lon {:.4})",
        opts.start_ymd.0, opts.start_ymd.1, opts.start_ymd.2,
        opts.end_ymd.0, opts.end_ymd.1, opts.end_ymd.2,
        opts.loc_name, opts.lat, opts.lon
    );
    if let Some(ref dir) = opts.export_dir {
        println!("  Export Target  : {dir}");
    }
    println!("================================================================================\n");
    println!("ACCURACY SPECIFICATIONS & METHODOLOGICAL BOUNDS");
    println!("--------------------------------------------------------------------------------");
    println!("1. Solver Convergence Tolerance (Root Finding Precision):");
    println!("   - Angular Residual : < 1.0e-7 degrees (~0.00036 arcsec mathematical convergence)");
    println!("2. Ephemeris Intrinsic Precision (Vedaksha Analytical Model):");
    println!("   - Major Bodies     : Analytical series (VSOP87A + ELP/MPP02), JPL Horizons < 0.25 arcsec.");
    println!("3. Ayanamsha Implementation:");
    println!("   - Formulation      : Indian Official Lahiri True Ayanamsha anchored to primary source.");
    println!("================================================================================\n");
}

fn print_console_event(exported: &ExportedEvent) {
    println!("--------------------------------------------------------------------------------");
    println!("[{}] [{}] {}", exported.category, exported.relevance, exported.name);
    println!("  1. Global Event Moment : {}", exported.utc_moment);
    println!("     Local Reference ({}) : {}", exported.chart.location_name, exported.local_moment);
    println!("     Julian Day (UT1)   : {:.6}", exported.julian_day_ut1);
    println!(
        "  2. Solver Convergence  : residual = {:.2e}, iterations = {}",
        exported.solver_residual, exported.solver_iterations
    );
    println!(
        "  3. {} Vedic Chart (Lahiri Sidereal / Whole Sign / True Node):",
        exported.chart.location_name
    );
    println!(
        "     - Sidereal Lagna   : {} {:02.2}° (H1)",
        exported.chart.lagna_sign, exported.chart.lagna_degree
    );

    let key_names = ["Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn", "Rahu"];
    let key_planets: Vec<String> = exported
        .chart
        .planets
        .iter()
        .filter(|p| key_names.contains(&p.name.as_str()))
        .map(|p| {
            let retro = if p.is_retrograde { " [R]" } else { "" };
            let combust = if p.is_combust { " [C]" } else { "" };
            format!("{}:{}{}{}({:02.1}°) H{}", p.name, p.sign, retro, combust, p.sign_degree, p.house)
        })
        .collect();
    println!("     - Key Placements   : {}", key_planets.join(" | "));

    if !exported.signals.stelliums.is_empty() {
        let stelliums: Vec<String> = exported
            .signals
            .stelliums
            .iter()
            .map(|s| format!("{}: [{}] ({} bodies)", s.sign, s.bodies.join(", "), s.count))
            .collect();
        println!("     - Stelliums        : {}", stelliums.join(" | "));
    }
    let tight_conj: Vec<String> = exported
        .signals
        .conjunctions
        .iter()
        .filter(|c| c.orb_tier == "exact" || c.orb_tier == "tight")
        .map(|c| format!("{}-{} ({:.1}° [{}])", c.body1, c.body2, c.distance_deg, c.orb_tier))
        .collect();
    if !tight_conj.is_empty() {
        println!("     - Key Conjunctions : {}", tight_conj.join(" | "));
    }
    let sig = &exported.signals;
    println!(
        "     - Decomposed Score : Total {} [{}] (Type: {}, Station: {}, Eclipse: {}, Aspect: {}, Conc: {}, Combust: {})",
        sig.total_priority_score, sig.priority_tier, sig.event_type_score, sig.station_score,
        sig.eclipse_score, sig.aspect_score, sig.concentration_score, sig.combust_score
    );
}

fn main() {
    let args: Vec<String> = env::args().collect();
    let opts = parse_cli_options(&args);
    if opts.show_help {
        println!("Usage: cargo run --release --example astronomical_events [START_DATE] [END_DATE] [--lat LAT] [--lon LON] [--export DIR]");
        println!("       Dates in YYYY-MM-DD format. Default: 2026-09-24 to 2027-04-20 (Seoul)");
        return;
    }

    let start_jd = calendar_to_jd(opts.start_ymd.0, opts.start_ymd.1, f64::from(opts.start_ymd.2));
    let end_jd = calendar_to_jd(opts.end_ymd.0, opts.end_ymd.1, f64::from(opts.end_ymd.2));
    print_methodology_banner(&opts);

    let timer = std::time::Instant::now();
    let events = find_astronomical_events(start_jd, end_jd);
    println!(
        "Found {} astronomical events in {:.2?} (High-speed periodic leap scan).\n",
        events.len(),
        timer.elapsed()
    );

    let mut exported_events = Vec::with_capacity(events.len());
    for event in &events {
        let exported = build_exported_event(event, opts.lat, opts.lon, &opts.loc_name);
        print_console_event(&exported);
        exported_events.push(exported);
    }

    let payload = MundaneExportPayload {
        engine: "Vedaksha Analytical Engine (fortune-core)".to_string(),
        start_date: format!("{:04}-{:02}-{:02}", opts.start_ymd.0, opts.start_ymd.1, opts.start_ymd.2),
        end_date: format!("{:04}-{:02}-{:02}", opts.end_ymd.0, opts.end_ymd.1, opts.end_ymd.2),
        location_name: opts.loc_name,
        latitude: opts.lat,
        longitude: opts.lon,
        total_events: exported_events.len(),
        events: exported_events,
    };

    if let Some(ref dir_str) = opts.export_dir {
        write_export_bundle(dir_str, &payload);
    }

    println!("\n================================================================================");
    println!("  ALL {} EVENTS PROCESSED IN {:.2?} TOTAL TIME", payload.total_events, timer.elapsed());
    println!("================================================================================\n");
}
