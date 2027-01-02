#![allow(dead_code, unused_imports)]

use std::collections::HashMap;

pub use fortune_core::celestial::{
    format_longitude_dm, format_longitude_dms, CalendarDateTime, GeoCoordinate, ZODIAC_SIGNS,
};
use fortune_core::vedic::RASHI_NAMES;
use fortune_core::western::dignity::PlanetDignityReport;
use fortune_core::western::fixed_stars::FixedStarConjunction;
use fortune_core::{Gender, WesternHouseSystem};

pub struct BirthCliArgs {
    pub dt: CalendarDateTime,
    pub loc: GeoCoordinate,
    pub gender: Gender,
}

pub fn short_rashi_name(sign_idx: usize) -> &'static str {
    let full = RASHI_NAMES[sign_idx % 12];
    full.split(" (").next().unwrap_or(full)
}

pub fn format_rashi(sign_idx: u8, deg_in_sign: f64) -> String {
    let d = deg_in_sign.floor() as u32;
    let m = ((deg_in_sign - f64::from(d)) * 60.0).floor() as u32;
    format!("{} {:02}°{:02}'", short_rashi_name(usize::from(sign_idx)), d, m.min(59))
}

pub fn format_utc_offset(utc_offset_hours: f64) -> String {
    let sign = if utc_offset_hours >= 0.0 { "+" } else { "-" };
    let abs_hours = utc_offset_hours.abs();
    let h = abs_hours.floor() as u32;
    let m = ((abs_hours - f64::from(h)) * 60.0).round() as u32;
    format!("UTC{sign}{h:02}:{m:02}")
}

pub fn print_required_birth_args() {
    eprintln!("  <year>         : Calendar year (e.g. 1990)");
    eprintln!("  <month>        : Month 1-12");
    eprintln!("  <day>          : Day 1-31");
    eprintln!("  <hour>         : Birth hour 0-23");
    eprintln!("  <minute>       : Birth minute 0-59");
    eprintln!("  <latitude>     : Observer latitude -90.0 to 90.0 (e.g. 37.5665)");
    eprintln!("  <longitude>    : Observer longitude -180.0 to 180.0 (e.g. 126.9780)");
    eprintln!("  <gender>       : 'male' / '남' or 'female' / '여'");
}

fn parse_u32_range(raw: &str, name: &str, min: u32, max: u32) -> Result<u32, String> {
    match raw.parse::<u32>() {
        Ok(v) if (min..=max).contains(&v) => Ok(v),
        _ => Err(format!("Invalid {name} '{raw}' (must be {min}-{max}).")),
    }
}

fn parse_f64_range(raw: &str, name: &str, min: f64, max: f64) -> Result<f64, String> {
    match raw.parse::<f64>() {
        Ok(v) if (min..=max).contains(&v) => Ok(v),
        _ => Err(format!("Invalid {name} '{raw}' (must be between {min:.1} and {max:.1}).")),
    }
}

pub fn parse_gender_arg(raw: &str) -> Result<Gender, String> {
    match raw.trim().to_lowercase().as_str() {
        "m" | "male" | "남" | "남자" => Ok(Gender::Male),
        "f" | "female" | "여" | "여자" => Ok(Gender::Female),
        other => Err(format!("Invalid gender '{other}'. Must be 'male' or 'female'.")),
    }
}

pub fn parse_required_birth_args(args: &[String]) -> Result<BirthCliArgs, String> {
    let year: i32 = args[1]
        .parse()
        .map_err(|_| format!("Invalid year '{}'.", args[1]))?;
    let month = parse_u32_range(&args[2], "month", 1, 12)?;
    let day = parse_u32_range(&args[3], "day", 1, 31)?;
    let hour = parse_u32_range(&args[4], "hour", 0, 23)?;
    let minute = parse_u32_range(&args[5], "minute", 0, 59)?;
    let latitude = parse_f64_range(&args[6], "latitude", -90.0, 90.0)?;
    let longitude = parse_f64_range(&args[7], "longitude", -180.0, 180.0)?;
    let gender = parse_gender_arg(&args[8])?;
    Ok(BirthCliArgs {
        dt: CalendarDateTime::new(year, month, day, hour, minute, 0.0),
        loc: GeoCoordinate::new(latitude, longitude),
        gender,
    })
}

pub fn parse_house_system_arg(raw: &str) -> Result<WesternHouseSystem, String> {
    match raw.trim().to_lowercase().as_str() {
        "regiomontanus" | "regio" | "medieval" => Ok(WesternHouseSystem::Regiomontanus),
        "wholesign" | "whole_sign" | "whole" | "hellenistic" => Ok(WesternHouseSystem::WholeSign),
        other => Err(format!("Unknown house system '{other}'.")),
    }
}

pub fn strip_cli_flags(
    raw_args: &[String],
    known_flags: &[&str],
) -> (HashMap<String, String>, Vec<String>) {
    let mut flags = HashMap::new();
    let mut positional = Vec::with_capacity(raw_args.len());
    let mut idx = 0;
    while idx < raw_args.len() {
        let arg = &raw_args[idx];
        if known_flags.contains(&arg.as_str()) && idx + 1 < raw_args.len() {
            flags.insert(arg.clone(), raw_args[idx + 1].clone());
            idx += 2;
        } else {
            positional.push(arg.clone());
            idx += 1;
        }
    }
    (flags, positional)
}

pub fn format_dignity_status_tags(d: &PlanetDignityReport, weighted: bool, empty_label: &str) -> String {
    let specs = if weighted {
        [
            (d.is_in_domicile, "Domicile(+5)"),
            (d.is_in_exaltation, "Exaltation(+4)"),
            (d.is_in_triplicity, "Triplicity(+3)"),
            (d.is_in_term, "Term(+2)"),
            (d.is_in_face, "Face(+1)"),
            (d.is_in_detriment, "Detriment(-5)"),
            (d.is_in_fall, "Fall(-4)"),
            (d.is_peregrine, "Peregrine(-5)"),
        ]
    } else {
        [
            (d.is_in_domicile, "Domicile"),
            (d.is_in_exaltation, "Exaltation"),
            (d.is_in_triplicity, "Triplicity"),
            (d.is_in_term, "Term"),
            (d.is_in_face, "Face"),
            (d.is_in_detriment, "Detriment"),
            (d.is_in_fall, "Fall"),
            (d.is_peregrine, "Peregrine"),
        ]
    };
    let tags: Vec<&str> = specs.into_iter().filter_map(|(ok, s)| ok.then_some(s)).collect();
    if tags.is_empty() { empty_label.to_string() } else { tags.join(", ") }
}

pub fn print_detailed_fixed_stars(header: &str, stars: &[FixedStarConjunction]) {
    println!("{header}");
    if stars.is_empty() {
        println!("  No conjunctions with major traditional fixed stars detected.");
        return;
    }
    for fsc in stars {
        let status_tag = if fsc.is_qualified {
            format!(" [Qualified: {}]", fsc.qualification_reason)
        } else {
            format!(" [Filtered: {}]", fsc.qualification_reason)
        };
        let vis_tag = if fsc.is_visible {
            format!(" [Visible (Culm: {:+.1}°)]", fsc.max_altitude)
        } else {
            format!(" [Below Horizon (Culm: {:+.1}°)]", fsc.max_altitude)
        };
        println!(
            "  * {} ({}) conj {} : Orb {:.2}°, Lat {:+.1}°, Mag {:.2} (Star at {}){}{}",
            fsc.star_name,
            fsc.korean_name,
            fsc.body_name,
            fsc.orb,
            fsc.star_latitude,
            fsc.star_magnitude,
            format_longitude_dms(fsc.star_longitude),
            status_tag,
            vis_tag
        );
        println!("    Nature : {}", fsc.nature);
        println!("    Meaning: {}", fsc.meaning);
    }
}
