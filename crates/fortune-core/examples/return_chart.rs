//! Planetary Return Chart & Inter-Chart Aspects CLI Tool.
//!
//! Usage:
//!   cargo run --example return_chart -- <birth_year> <birth_month> <birth_day> <birth_hour> <birth_minute> <latitude> <longitude> <target_year> <return_body> [--orb <deg>] [--house <system>]

mod common;

use common::{format_longitude_dm as format_deg, parse_house_system_arg, strip_cli_flags};
use fortune_core::western::predictive::{
    calculate_planetary_return, PlanetaryReturnRequest, PlanetaryReturnResult,
};
use fortune_core::{
    calculate_fortune_western, CalendarDateTime, FortuneCalculationInput, Gender, GeoCoordinate,
    WesternChart, WesternHouseSystem,
};
use std::env;

struct ReturnCliConfig {
    birth_dt: CalendarDateTime,
    loc: GeoCoordinate,
    target_year: i32,
    return_body: String,
    orb: f64,
    house_sys: WesternHouseSystem,
}

fn parse_return_cli_config() -> ReturnCliConfig {
    let raw_args: Vec<String> = env::args().collect();
    let (flags, args) = strip_cli_flags(&raw_args, &["--orb", "--house"]);
    let orb = flags.get("--orb").and_then(|v| v.parse::<f64>().ok()).unwrap_or(2.0);
    let house_sys = flags
        .get("--house")
        .and_then(|s| parse_house_system_arg(s).ok())
        .unwrap_or(WesternHouseSystem::Regiomontanus);

    if args.len() >= 10 {
        let birth_dt = CalendarDateTime::new(
            args[1].parse().unwrap_or(1990),
            args[2].parse().unwrap_or(5),
            args[3].parse().unwrap_or(15),
            args[4].parse().unwrap_or(14),
            args[5].parse().unwrap_or(30),
            0.0,
        );
        let loc = GeoCoordinate::new(
            args[6].parse().unwrap_or(37.5665),
            args[7].parse().unwrap_or(126.9780),
        );
        return ReturnCliConfig {
            birth_dt,
            loc,
            target_year: args[8].parse().unwrap_or(2026),
            return_body: args[9].clone(),
            orb,
            house_sys,
        };
    }

    println!("===============================================================================");
    println!("Planetary Return Chart & Inter-Chart Aspects CLI Tool");
    println!("===============================================================================");
    println!("Usage: cargo run --example return_chart -- <birth_y> <birth_m> <birth_d> <birth_h> <birth_min> <lat> <lon> <target_year> <return_body> [--orb <deg>] [--house <system>]");
    println!("Defaulting to: 1990-05-15 14:30 Seoul (37.5665N, 126.9780E), 2026 Sun Return, Orb 2.0°");
    println!("===============================================================================");
    ReturnCliConfig {
        birth_dt: CalendarDateTime::new(1990, 5, 15, 14, 30, 0.0),
        loc: GeoCoordinate::new(37.5665, 126.9780),
        target_year: 2026,
        return_body: "Sun".to_string(),
        orb,
        house_sys,
    }
}

fn print_natal_summary(cfg: &ReturnCliConfig, chart: &WesternChart) {
    println!("===============================================================================");
    println!(
        "Natal Chart Placements ({:04}-{:02}-{:02} {:02}:{:02} Local, Lat: {:.4}, Lon: {:.4}):",
        cfg.birth_dt.year, cfg.birth_dt.month, cfg.birth_dt.day,
        cfg.birth_dt.hour, cfg.birth_dt.minute, cfg.loc.latitude, cfg.loc.longitude
    );
    println!("  • ASC: {}", format_deg(chart.ascendant));
    println!("  • MC : {}", format_deg(chart.midheaven));
    for p in &chart.planets {
        let rx_str = if p.is_retrograde { " [Rx]" } else { "" };
        println!("  • {:<8}{}: {}", p.name, rx_str, format_deg(p.longitude));
    }
    for n in &chart.nodes {
        println!("  • {:<8}    : {}", n.name, format_deg(n.longitude));
    }
    println!("-------------------------------------------------------------------------------");
}

fn print_single_return_report(
    idx: usize,
    ret: &PlanetaryReturnResult,
    house_sys: WesternHouseSystem,
    orb: f64,
) {
    let rx_str = if ret.is_retrograde { " [Retrograde]" } else { " [Direct]" };
    println!("###############################################################################");
    println!("### [{:02}] {} Return: {} (JD: {:.4})", idx + 1, ret.return_body, ret.return_date_utc, ret.exact_jd_ut1);
    println!("* Exact Return Body Longitude: {} ({}, {:+0.3}°/day)", format_deg(ret.body_longitude), rx_str, ret.speed);
    println!("* Return Angles & Cusps (House: {}):", house_sys.display_name());
    println!("  • Return ASC: {}", format_deg(ret.ascendant));
    println!("  • Return MC : {}", format_deg(ret.midheaven));
    for (row_prefix, slice_start) in [("  • Cusps:", 0usize), ("          ", 6usize)] {
        let row: Vec<String> = (slice_start..(slice_start + 6))
            .map(|i| format!("{}: {}", i + 1, format_deg(ret.house_cusps[i])))
            .collect();
        println!("{row_prefix} {}", row.join(", "));
    }
    println!("\n* Return Planetary Positions:");
    for p in &ret.return_planets {
        let p_rx = if p.is_retrograde { " [Rx]" } else { "" };
        println!("  • {:<10}{}: {}", p.name, p_rx, format_deg(p.progressed_longitude));
    }
    println!("\n* Inter-Chart Aspects (Return Points vs Natal Points, Orb <= {:.2}°):", orb);
    println!("| Return Point | Return Lon | Aspect | Natal Point | Natal Lon | Orb |");
    println!("|---|---|---|---|---|---|");
    for a in &ret.natal_aspects {
        println!(
            "| {:<12} | {:<15} | {:<11} | {:<11} | {:<15} | {:.2}° |",
            format!("Ret {}", a.return_point), format_deg(a.return_longitude), a.aspect_type,
            format!("Nat {}", a.natal_point), format_deg(a.natal_longitude), a.orb
        );
    }
    if !ret.return_internal_aspects.is_empty() {
        println!("\n* Return Chart Internal Aspects (Orb <= {:.2}°):", orb);
        for ia in &ret.return_internal_aspects {
            println!("  - Ret {:<8} {:<11} Ret {:<8} (Orb: {:.2}°)", ia.moving_body, ia.aspect_type, ia.natal_body, ia.orb);
        }
    }
    println!("-------------------------------------------------------------------------------");
}

fn main() {
    let cfg = parse_return_cli_config();
    let mut natal_input = FortuneCalculationInput::new(cfg.birth_dt, cfg.loc, Gender::Male);
    natal_input.western_house_system = Some(cfg.house_sys);
    let natal_chart = calculate_fortune_western(natal_input).expect("Natal chart calculation failed");
    print_natal_summary(&cfg, &natal_chart.western);

    println!(
        "Calculating {} Return(s) in {} (House: {}, Orb Limit: {:.2}°)...",
        cfg.return_body, cfg.target_year, cfg.house_sys.display_name(), cfg.orb
    );
    let start_time = std::time::Instant::now();
    let returns = calculate_planetary_return(&PlanetaryReturnRequest {
        birth_dt: cfg.birth_dt,
        location: cfg.loc,
        timezone_id: None,
        target_year: cfg.target_year,
        return_body_name: &cfg.return_body,
        house_system: Some(cfg.house_sys.to_vedaksha_system()),
        aspect_max_orb: Some(cfg.orb),
    })
    .expect("Planetary return calculation failed");

    println!("Found {} return event(s) in {:.2?}:\n", returns.len(), start_time.elapsed());
    if returns.is_empty() {
        println!("No return event found for {} in year {}.", cfg.return_body, cfg.target_year);
        println!("(Outer planets like Jupiter, Saturn, Uranus take multiple years to complete a cycle)");
    } else {
        for (idx, ret) in returns.iter().enumerate() {
            print_single_return_report(idx, ret, cfg.house_sys, cfg.orb);
        }
    }
    println!("===============================================================================");
}
