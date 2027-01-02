//! Bounded Range Transit Events Timeline CLI Tool.
//!
//! Usage:
//!   cargo run --example transit_events -- <birth_year> <birth_month> <birth_day> <birth_hour> <birth_minute> <latitude> <longitude> <start_year> <start_month> <start_day> <end_year> <end_month> <end_day> [moving_bodies] [natal_targets] [--orb <deg>]

mod common;

use common::{format_longitude_dm as format_deg, strip_cli_flags};
use fortune_core::western::predictive::{
    find_in_orb_transit_days, find_transit_events, TransitSearchQuery, NATAL_CUSP_NAMES,
};
use fortune_core::{
    calculate_fortune_western, CalendarDateTime, FortuneCalculationInput, Gender, GeoCoordinate,
    WesternChart, WesternHouseSystem,
};
use std::env;

struct TransitCliConfig {
    birth_dt: CalendarDateTime,
    loc: GeoCoordinate,
    query: TransitSearchQuery,
    orb_limit: Option<f64>,
}

fn parse_csv_filter(raw: Option<&String>) -> Option<Vec<String>> {
    let text = raw.map(String::as_str)?;
    if text.is_empty() || text == "all" {
        return None;
    }
    Some(text.split(',').map(|s| s.trim().to_string()).collect())
}

fn default_aspect_types() -> Option<Vec<String>> {
    Some(
        ["Conjunction", "Opposition", "Square", "Trine", "Sextile"]
            .into_iter()
            .map(str::to_string)
            .collect(),
    )
}

fn parse_transit_cli_config() -> TransitCliConfig {
    let raw_args: Vec<String> = env::args().collect();
    let (flags, args) = strip_cli_flags(&raw_args, &["--orb"]);
    let orb_limit = flags.get("--orb").and_then(|v| v.parse::<f64>().ok());

    if args.len() >= 14 {
        let birth_dt = CalendarDateTime::new(
            args[1].parse().expect("Invalid birth_year"),
            args[2].parse().expect("Invalid birth_month"),
            args[3].parse().expect("Invalid birth_day"),
            args[4].parse().expect("Invalid birth_hour"),
            args[5].parse().expect("Invalid birth_minute"),
            0.0,
        );
        let loc = GeoCoordinate::new(
            args[6].parse().expect("Invalid latitude"),
            args[7].parse().expect("Invalid longitude"),
        );
        let query = TransitSearchQuery {
            start_year: args[8].parse().expect("Invalid start_year"),
            start_month: args[9].parse().expect("Invalid start_month"),
            start_day: args[10].parse().expect("Invalid start_day"),
            end_year: args[11].parse().expect("Invalid end_year"),
            end_month: args[12].parse().expect("Invalid end_month"),
            end_day: args[13].parse().expect("Invalid end_day"),
            moving_bodies: parse_csv_filter(args.get(14)),
            natal_targets: parse_csv_filter(args.get(15)),
            aspect_types: default_aspect_types(),
        };
        return TransitCliConfig { birth_dt, loc, query, orb_limit };
    }

    println!("===============================================================================");
    println!(" Bounded Range Transit Events Timeline CLI");
    println!("===============================================================================");
    println!("Usage: cargo run --example transit_events -- <by> <bm> <bd> <bh> <bmin> <lat> <lon> <sy> <sm> <sd> <ey> <em > <ed> [moving] [targets] [--orb <deg>]");
    println!("(No arguments provided: Running with default 1990-05-15 Seoul Natal & 2026 Year Range)");
    println!("-------------------------------------------------------------------------------");
    TransitCliConfig {
        birth_dt: CalendarDateTime::new(1990, 5, 15, 14, 30, 0.0),
        loc: GeoCoordinate::new(37.5665, 126.9780),
        query: TransitSearchQuery {
            start_year: 2026, start_month: 1, start_day: 1,
            end_year: 2026, end_month: 12, end_day: 31,
            moving_bodies: None,
            natal_targets: None,
            aspect_types: default_aspect_types(),
        },
        orb_limit,
    }
}

fn collect_and_print_natal_points(chart: &WesternChart) -> Vec<(&str, f64)> {
    let mut natal_points: Vec<(&str, f64)> = Vec::new();
    natal_points.push(("ASC", chart.ascendant));
    natal_points.push(("MC", chart.midheaven));
    for (i, &cusp_deg) in chart.house_cusps.iter().enumerate() {
        natal_points.push((NATAL_CUSP_NAMES[i], cusp_deg));
    }
    for p in &chart.planets {
        if p.name != "Rahu" && p.name != "Ketu" {
            natal_points.push((p.name.as_str(), p.longitude));
        }
    }

    println!("Natal Chart Placements:");
    println!("  • ASC: {}", format_deg(chart.ascendant));
    println!("  • MC : {}", format_deg(chart.midheaven));
    for (i, &cusp_deg) in chart.house_cusps.iter().enumerate() {
        println!("  • {:<7}: {}", NATAL_CUSP_NAMES[i], format_deg(cusp_deg));
    }
    for &(name, lon) in &natal_points {
        if !name.starts_with("Cusp") && name != "ASC" && name != "MC" {
            println!("  • {:<7}: {}", name, format_deg(lon));
        }
    }
    println!("-------------------------------------------------------------------------------");
    natal_points
}

fn print_in_orb_days_report(query: &TransitSearchQuery, natal_points: &[(&str, f64)], orb: f64) {
    println!(
        "Scanning dates where transit planets touch target within {:.2}° between {:04}-{:02}-{:02} and {:04}-{:02}-{:02}...",
        orb, query.start_year, query.start_month, query.start_day, query.end_year, query.end_month, query.end_day
    );
    let start_time = std::time::Instant::now();
    let days = find_in_orb_transit_days(query, natal_points, orb).expect("Search failed");
    println!("Found {} qualifying transit dates in {:.2?}:\n", days.len(), start_time.elapsed());

    for (idx, day) in days.iter().enumerate() {
        println!("### [{:02}] Date: {} (JD: {:.2})", idx + 1, day.date_formatted, day.jd);
        println!("* Trigger Contacts (orb <= {:.2}°):", orb);
        for c in &day.trigger_contacts {
            println!(
                "  - Tr {:<8} {:<11} Nat {:<8} (Orb: {:.2}° | Tr: {}, Nat: {})",
                c.transiting_planet, c.aspect_type, c.natal_planet, c.orb,
                format_deg(c.transiting_longitude), format_deg(c.natal_longitude)
            );
        }
        println!("* Transit Planetary Positions on {}:", day.date_formatted);
        for p in &day.snapshot_planets {
            let rx_str = if p.is_retrograde { " [Rx]" } else { "" };
            println!("  • {:<8}{}: {} ({:+0.2}°/d)", p.name, rx_str, format_deg(p.tropical_longitude), p.speed);
        }
        if !day.all_active_transits.is_empty() {
            println!("* All Active Natal Transits (Orb <= 2.0°):");
            for t in &day.all_active_transits {
                println!("  - Tr {:<8} {:<11} Nat {:<8} (Orb: {:.2}°)", t.transiting_planet, t.aspect_type, t.natal_planet, t.orb);
            }
        }
        println!("-------------------------------------------------------------------------------");
    }
}

fn print_exact_hits_report(query: &TransitSearchQuery, natal_points: &[(&str, f64)]) {
    println!(
        "Searching exact transit hits between {:04}-{:02}-{:02} and {:04}-{:02}-{:02}...",
        query.start_year, query.start_month, query.start_day, query.end_year, query.end_month, query.end_day
    );
    let start_time = std::time::Instant::now();
    let hits = find_transit_events(query, natal_points).expect("Search failed");
    println!("Found {} exact transit events in {:.2?}:\n", hits.len(), start_time.elapsed());
    println!("| Exact UTC Date/Time | Transiting Planet | Aspect | Natal Target | Tr Lon | Nat Lon | Status |");
    println!("|---|---|---|---|---|---|---|");

    for hit in &hits {
        let rx_str = if hit.is_retrograde { "Rx" } else { "Direct" };
        println!(
            "| {} | {:<10} | {:<11} | {:<12} | {} | {} | {} ({:+0.2}°/d) |",
            hit.utc_date_time, hit.moving_body, hit.aspect_type, hit.natal_point,
            format_deg(hit.moving_longitude), format_deg(hit.natal_longitude), rx_str, hit.moving_speed
        );
    }
}

fn main() {
    let cfg = parse_transit_cli_config();
    let mut input = FortuneCalculationInput::new(cfg.birth_dt, cfg.loc, Gender::Male);
    input.western_house_system = Some(WesternHouseSystem::Regiomontanus);
    let western = calculate_fortune_western(input).expect("Natal calculation failed");
    let natal_points = collect_and_print_natal_points(&western.western);

    if let Some(orb) = cfg.orb_limit {
        print_in_orb_days_report(&cfg.query, &natal_points, orb);
    } else {
        print_exact_hits_report(&cfg.query, &natal_points);
    }
    println!("\n===============================================================================");
}
