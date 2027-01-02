//! Western Natal Chart Calculation CLI.
//!
//! Deterministically calculates and displays a complete Western tropical natal chart
//! including William Lilly Medieval or Vettius Valens Hellenistic analysis.

mod common;

use common::{
    format_dignity_status_tags, format_longitude_dms as format_deg, format_utc_offset,
    parse_house_system_arg, parse_required_birth_args, print_detailed_fixed_stars,
    print_required_birth_args, BirthCliArgs, ZODIAC_SIGNS,
};
use fortune_core::western::dignity::DOMICILE_RULERS;
use fortune_core::western::hellenistic::HellenisticData;
use fortune_core::western::parts::ArabicPart;
use fortune_core::western::syzygy::PrenatalSyzygy;
use fortune_core::{
    calculate_fortune_western, FortuneCalculationInput, WesternCalculationOutput, WesternChart,
    WesternHouseSystem, WesternTraditionalData,
};
use std::env;

fn print_usage_and_exit() -> ! {
    eprintln!("============================================================");
    eprintln!("  FORTUNE NOTE - WESTERN NATAL CHART CLI");
    eprintln!("============================================================");
    eprintln!("Usage:");
    eprintln!("  cargo run -p fortune-core --example western_natal -- \\");
    eprintln!("    <year> <month> <day> <hour> <minute> <latitude> <longitude> <gender> [house_system]");
    eprintln!();
    eprintln!("Required Arguments:");
    print_required_birth_args();
    eprintln!();
    eprintln!("Optional Arguments:");
    eprintln!("  [house_system] : 'regiomontanus' / 'medieval' (default), 'wholesign' / 'hellenistic'");
    std::process::exit(1);
}

fn print_header_and_baseline(
    birth: &BirthCliArgs,
    house_system: WesternHouseSystem,
    output: &WesternCalculationOutput,
) {
    println!("============================================================");
    println!("       FORTUNE NOTE - WESTERN TROPICAL NATAL CHART          ");
    println!("============================================================");
    println!(
        "Local Birth    : {:04}-{:02}-{:02} {:02}:{:02}",
        birth.dt.year, birth.dt.month, birth.dt.day, birth.dt.hour, birth.dt.minute
    );
    println!(
        "Timezone       : {} ({})",
        output.timezone_id,
        format_utc_offset(output.utc_offset_hours)
    );
    println!("Observer Coords: Lat {:.4}°, Lon {:.4}°", birth.loc.latitude, birth.loc.longitude);
    println!("Gender         : {:?} (Marriage lot branch applied)", birth.gender);
    println!("House System   : {}", house_system.display_name());
    println!("------------------------------------------------------------\n");

    println!("[1. Astronomical Baseline]");
    println!("  Julian Day (UT1) : {:.6}", output.ephemeris.jd_ut1);
    println!("  RAMC             : {:.4}°", output.ephemeris.ramc);
    println!("  True Obliquity   : {:.4}°\n", output.ephemeris.true_obliquity_deg);
}

fn print_angles_and_houses(chart: &WesternChart, house_system: WesternHouseSystem) {
    let asc = chart.ascendant;
    let mc = chart.midheaven;
    let dsc = (asc + 180.0).rem_euclid(360.0);
    let ic = (mc + 180.0).rem_euclid(360.0);

    if house_system == WesternHouseSystem::WholeSign {
        let mc_h = fortune_core::western::determine_house(mc, &chart.house_cusps);
        println!("[2. Angles & Whole Sign Houses]");
        println!("  Ascendant  (ASC) : {}", format_deg(asc));
        println!("  Midheaven  (MC)  : {}  [Located in House {:02}]", format_deg(mc), mc_h);
        println!("  Descendant (DSC) : {}", format_deg(dsc));
        println!("  Imum Coeli (IC)  : {}", format_deg(ic));
        println!("  Houses (Sign = House):");
        for (i, cusp) in chart.house_cusps.iter().enumerate() {
            let sign_idx = (cusp / 30.0).floor() as usize % 12;
            let mc_tag = if (i + 1) as u8 == mc_h { " [MC Location]" } else { "" };
            println!(
                "    House {:02} : {:<11} (Ruler: {}){}",
                i + 1, ZODIAC_SIGNS[sign_idx], DOMICILE_RULERS[sign_idx].name(), mc_tag
            );
        }
    } else {
        println!("[2. Angles & House Cusps ({})]", house_system.display_name());
        println!("  Ascendant  (ASC) : {}", format_deg(asc));
        println!("  Midheaven  (MC)  : {}", format_deg(mc));
        println!("  Descendant (DSC) : {}", format_deg(dsc));
        println!("  Imum Coeli (IC)  : {}", format_deg(ic));
        println!("  Cusps:");
        for (i, cusp) in chart.house_cusps.iter().enumerate() {
            println!("    House {:02} : {}", i + 1, format_deg(*cusp));
        }
    }
    println!();
}

fn print_planets_and_major_aspects(chart: &WesternChart) {
    println!("[3. Planetary Positions (7 Classical + Lunar Nodes)]");
    for planet in &chart.planets {
        let retro = if planet.is_retrograde { " [Rx]" } else { "     " };
        println!(
            "  {:<8} : {}  (House {:02}){}  Speed: {:+0.3}°/day  Lat: {:+0.2}°",
            planet.name, format_deg(planet.longitude), planet.house_number, retro, planet.speed, planet.latitude
        );
    }
    for node in &chart.nodes {
        let retro = if node.is_retrograde { " [Rx]" } else { "     " };
        println!("  {:<10} : {}  (House {:02}){}", node.name, format_deg(node.longitude), node.house_number, retro);
    }
    println!("\n[4. Major Aspects (Standard Angular Relationships)]");
    if chart.aspects.is_empty() {
        println!("  No major aspects detected.");
    } else {
        for asp in &chart.aspects {
            let movement = if asp.is_applying { "Applying" } else { "Separating" };
            println!(
                "  {:<7} {:<11} {:<7} : Actual {:6.2}°, Orb {:4.2}° ({})",
                asp.planet1, asp.aspect_type, asp.planet2, asp.actual_angle, asp.orb, movement
            );
        }
    }
    println!();
}

fn print_prenatal_syzygy(header: &str, san: &PrenatalSyzygy) {
    println!("{header}");
    println!("  Type      : {}", san.syzygy_type);
    println!("  Longitude : {}", format_deg(san.longitude));
    println!("  UTC Moment: {}\n", san.exact_datetime_utc);
}

fn print_lots_table(header: &str, lots: &[ArabicPart]) {
    println!("{header}");
    for part in lots {
        println!(
            "  {:<18} : {}  (House {:02}, Ruler: {})",
            part.name, format_deg(part.longitude), part.house_number, part.ruler
        );
    }
    println!();
}

fn print_medieval_dignities_and_cusps(trad: &WesternTraditionalData) {
    println!("[5.4 Essential Dignities & Lilly Scores]");
    for d in &trad.planet_dignities {
        let dignities_str = format_dignity_status_tags(d, true, "-");
        println!(
            "  {:<8} | Total Score: {:+3} (Essential: {:+2}, Accidental: {:+2}) | [{}]",
            d.planet.name(), d.total_lilly_score, d.essential_score, d.accidental_score, dignities_str
        );
    }
    println!("\n[5.5 House Cusp Dignities & Almuten]");
    for cd in &trad.cusp_dignities {
        println!(
            "  House {:02} ({}) : Domicile: {:<7} | Exalt: {:<7} | Trip: {:<7} | Almuten: {:<7} (Score: {:02})",
            cd.house_number, format_deg(cd.cusp_degree), cd.domicile,
            cd.exaltation.as_deref().unwrap_or("-"), cd.triplicity, cd.almuten, cd.almuten_score
        );
    }
    println!();
}

fn print_medieval_aspects_receptions_antiscia(trad: &WesternTraditionalData) {
    println!("[5.6 Dynamic Traditional Aspects (Moiety of Orbs)]");
    if trad.traditional_aspects.is_empty() {
        println!("  None detected within moiety orbs.");
    } else {
        for asp in &trad.traditional_aspects {
            let motion = if asp.is_applying { "Applying" } else { "Separating" };
            let status = if asp.is_partile { format!("Partile ({motion})") } else { motion.to_string() };
            println!(
                "  {:<7} {:<11} {:<7} : Orb {:4.2}° / Max {:4.2}° | {} (To perfection: {:.2}°)",
                asp.planet1, asp.aspect_type, asp.planet2, asp.orb, asp.max_allowed_orb, status, asp.degrees_to_perfection
            );
        }
    }
    println!("\n[5.7 Mutual Receptions]");
    if trad.mutual_receptions.is_empty() {
        println!("  No classical mutual receptions detected.");
    } else {
        for mr in &trad.mutual_receptions {
            println!("  * {} ({})", mr.description, mr.reception_type);
        }
    }
    println!();
    print_lots_table("[5.8 Arabic Parts & Hermetic Lots]", &trad.arabic_parts);
    println!("[5.9 Antiscia & Contra-Antiscia (Solstice Reflection)]");
    for ant in &trad.antiscia {
        println!(
            "  {:<10} : Antiscion: {} | Contra-Antiscion: {}",
            ant.body_name, format_deg(ant.antiscion_longitude), format_deg(ant.contra_antiscion_longitude)
        );
    }
    println!();
}

fn print_medieval_analysis(trad: &WesternTraditionalData) {
    println!("============================================================");
    println!("  WILLIAM LILLY TRADITIONAL ASTROLOGY ANALYSIS");
    println!("============================================================");
    println!("[5.1 Planetary Hours]");
    println!(
        "  Day Ruler   : {} ({})",
        trad.planetary_hours.day_ruler,
        if trad.planetary_hours.is_day_hour { "Daytime" } else { "Nighttime" }
    );
    println!(
        "  Hour Ruler  : {} (Hour {:02})\n",
        trad.planetary_hours.hour_ruler, trad.planetary_hours.hour_number
    );
    println!("[5.2 Condition of the Moon]");
    println!(
        "  Phase             : {} (Elongation: {:.2}°)\n",
        trad.moon_condition.lunar_phase_name, trad.moon_condition.elongation_deg
    );
    if let Some(ref san) = trad.prenatal_syzygy {
        print_prenatal_syzygy("[5.3 Prenatal Syzygy (Syzygy Ante Nativitatem - SAN)]", san);
    }
    print_medieval_dignities_and_cusps(trad);
    print_medieval_aspects_receptions_antiscia(trad);
    print_detailed_fixed_stars("[5.10 Traditional Fixed Star Conjunctions (Orb <= 1.5°)]", &trad.fixed_star_conjunctions);
}

fn print_hellenistic_analysis(h: &HellenisticData) {
    println!("============================================================");
    println!("  HELLENISTIC ASTROLOGY ANALYSIS (VETTIUS VALENS / WHOLE SIGN)");
    println!("============================================================");
    println!("[5.1 Independent Angles & Planetary Action Points]");
    println!("  Ascendant  (ASC) : {} (Sign Index: {})", format_deg(h.angles.ascendant), h.angles.ascendant_sign);
    let mc_note = if h.angles.is_mc_in_10th {
        "House 10 (Culmination)".to_string()
    } else {
        format!("House {:02} (Special Action Point)", h.angles.midheaven_house)
    };
    println!("  Midheaven  (MC)  : {} ({})\n", format_deg(h.angles.midheaven), mc_note);

    println!("[5.2 Qualitative Planet Conditions (Hellenistic States)]");
    for pc in &h.planet_conditions {
        let asc_tag = if pc.is_ruler_of_asc { " [Lord of ASC]" } else { "" };
        println!("  {:<8} | Status: {:<12} | House {:02}{}", pc.name, pc.condition_label, pc.house_number, asc_tag);
    }
    println!();
    print_lots_table("[5.3 Hermetic Lots (Lots of Soul & Body)]", &h.lots);

    println!("[5.4 Sign-Based Aspects & Degree Contacts]");
    if h.aspects.is_empty() {
        println!("  No major sign-based aspects detected.");
    } else {
        for asp in &h.aspects {
            let partile_tag = if asp.is_partile { " [Partile <= 1°]" } else { "" };
            let app_tag = if asp.is_applying {
                format!("Applying ({:.2}° to perfection)", asp.degrees_to_perfection)
            } else {
                "Separating".to_string()
            };
            println!("  {:<7} {:<11} {:<7} : Orb {:4.2}° | {}{}", asp.planet1, asp.aspect_type, asp.planet2, asp.orb, app_tag, partile_tag);
        }
    }
    println!();
    if let Some(ref san) = h.prenatal_syzygy {
        print_prenatal_syzygy("[5.5 Prenatal Syzygy (SAN)]", san);
    }
    print_detailed_fixed_stars("[5.6 Traditional Fixed Star Conjunctions (Orb <= 1.5°)]", &h.fixed_star_conjunctions);
}

fn main() {
    let args: Vec<String> = env::args().collect();
    if args.len() < 9 || args.len() > 10 {
        print_usage_and_exit();
    }
    let birth = parse_required_birth_args(&args).unwrap_or_else(|err| {
        eprintln!("Error: {err}");
        std::process::exit(1);
    });
    let house_system = if args.len() == 10 {
        parse_house_system_arg(&args[9]).unwrap_or_else(|err| {
            eprintln!("Error: {err} Using Regiomontanus.");
            WesternHouseSystem::Regiomontanus
        })
    } else {
        WesternHouseSystem::Regiomontanus
    };

    let mut input = FortuneCalculationInput::new(birth.dt, birth.loc, birth.gender);
    input.western_house_system = Some(house_system);
    let output = calculate_fortune_western(input).unwrap_or_else(|e| {
        eprintln!("Western calculation failed: {e}");
        std::process::exit(1);
    });

    print_header_and_baseline(&birth, house_system, &output);
    print_angles_and_houses(&output.western, house_system);
    print_planets_and_major_aspects(&output.western);
    if let Some(ref trad) = output.western.traditional {
        print_medieval_analysis(trad);
    } else if let Some(ref h) = output.western.hellenistic {
        print_hellenistic_analysis(h);
    }
    println!("\n============================================================");
    println!("  END OF WESTERN NATAL CHART REPORT");
    println!("============================================================");
}
