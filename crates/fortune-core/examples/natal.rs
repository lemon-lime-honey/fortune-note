//! Natal chart deterministic calculation CLI tool.
//!
//! Excludes seconds according to birth chart requirements.
//! All 8 arguments (year, month, day, hour, minute, latitude, longitude, gender)
//! are strictly required with no arbitrary defaults.

mod common;

use chrono::Datelike;
use common::{
    format_dignity_status_tags, format_longitude_dms as format_deg, format_rashi,
    format_utc_offset, parse_required_birth_args, print_required_birth_args, short_rashi_name,
    BirthCliArgs,
};
use fortune_core::western::predictive::{
    calculate_predictive_suite, NatalPredictiveContext, PredictiveTarget,
};
use fortune_core::{
    calculate_fortune, CalendarDate, FortuneCalculationInput, FortuneCalculationOutput, SajuChart,
    VargaDivision, VedicChart, WesternChart, WesternTraditionalData,
};
use std::env;

fn print_usage_and_exit() -> ! {
    eprintln!(
        "Usage: cargo run --example natal -- <year> <month> <day> <hour> <minute> <latitude> <longitude> <gender>"
    );
    eprintln!();
    eprintln!("All 8 parameters are strictly required for a natal chart:");
    print_required_birth_args();
    std::process::exit(1);
}

fn print_header_and_ephemeris(birth: &BirthCliArgs, output: &FortuneCalculationOutput) {
    println!("============================================================");
    println!("  FORTUNE NOTE - NATAL CHART CALCULATION ENGINE");
    println!("============================================================");
    println!(
        "Local Birth : {:04}-{:02}-{:02} {:02}:{:02}",
        birth.dt.year, birth.dt.month, birth.dt.day, birth.dt.hour, birth.dt.minute
    );
    println!(
        "Coordinates : Lat {:.4}°, Lon {:.4}°",
        birth.loc.latitude, birth.loc.longitude
    );
    println!(
        "Timezone    : {} ({})",
        output.timezone_id,
        format_utc_offset(output.utc_offset_hours)
    );
    println!(
        "UTC Time    : {:04}-{:02}-{:02} {:02}:{:02}",
        output.utc_year, output.utc_month, output.utc_day, output.utc_hour, output.utc_minute
    );
    println!("Gender      : {:?}", birth.gender);
    println!("------------------------------------------------------------\n");

    println!("[1. Astronomical Ephemeris (UTC)]");
    println!("  Julian Day (UT1) : {:.6}", output.ephemeris.jd_ut1);
    println!("  RAMC             : {:.4}°", output.ephemeris.ramc);
    println!("  True Obliquity   : {:.4}°", output.ephemeris.true_obliquity_deg);
    println!("  Lahiri Ayanamsha : {:.4}°\n", output.ephemeris.true_ayanamsha_deg);
}

fn print_saju_section(saju: &SajuChart) {
    println!("[2. Saju (Four Pillars of Destiny)]");
    for (label, p) in [
        ("Year ", &saju.year_pillar),
        ("Month", &saju.month_pillar),
        ("Day  ", &saju.day_pillar),
        ("Hour ", &saju.hour_pillar),
    ] {
        println!("  {label} Pillar : {} ({})", p.korean(), p.hanja());
    }
    println!(
        "  DaeUn Number : {} ({})",
        saju.daeun_number,
        if saju.is_forward_daeun { "Forward 순행" } else { "Reverse 역행" }
    );
    print!("  DaeUn Cycles : ");
    for period in &saju.daeun_periods {
        print!("[{:02}세: {}({})] ", period.start_age, period.pillar.korean(), period.pillar.hanja());
    }
    println!("\n");
}

fn print_western_placements(western: &WesternChart) {
    println!("[3. Western Astrology (Tropical, Regiomontanus)]");
    println!("  Ascendant (ASC) : {}", format_deg(western.ascendant));
    println!("  Midheaven (MC)  : {}", format_deg(western.midheaven));
    println!("  Houses (Regiomontanus Cusps):");
    for (i, cusp) in western.house_cusps.iter().enumerate() {
        println!("    House {:02} : {}", i + 1, format_deg(*cusp));
    }
    println!("  Classical Planets (7):");
    for planet in &western.planets {
        let retro = if planet.is_retrograde { " [R]" } else { "" };
        println!(
            "    {:<8} : {} (House {:02}){} [Speed: {:+0.2}°/day]",
            planet.name, format_deg(planet.longitude), planet.house_number, retro, planet.speed
        );
    }
    println!("  Lunar Nodes (Dragon's Head & Tail):");
    for node in &western.nodes {
        let retro = if node.is_retrograde { " [R]" } else { "" };
        println!("    {:<10} : {} (House {:02}){}", node.name, format_deg(node.longitude), node.house_number, retro);
    }
    println!("  Major Aspects (Classical Planets):");
    if western.aspects.is_empty() {
        println!("    None detected within standard orbs.");
    } else {
        for asp in &western.aspects {
            let dynamic = if asp.is_applying { "Applying" } else { "Separating" };
            println!(
                "    {:<7} {:<10} {:<7} (Actual: {:.2}°, Orb: {:.2}°, {})",
                asp.planet1, asp.aspect_type, asp.planet2, asp.actual_angle, asp.orb, dynamic
            );
        }
    }
    println!();
}

fn print_western_traditional_summary(trad: &WesternTraditionalData) {
    println!("[3-B. William Lilly Traditional Analysis]");
    println!(
        "  Planetary Hours : Day of {}, Hour of {}",
        trad.planetary_hours.day_ruler, trad.planetary_hours.hour_ruler
    );
    println!(
        "  Moon Condition  : Phase [{}] (Elongation: {:.2}°)",
        trad.moon_condition.lunar_phase_name, trad.moon_condition.elongation_deg
    );
    if let Some(ref san) = trad.prenatal_syzygy {
        println!(
            "  Prenatal Syzygy : {} at {} (UTC: {})",
            san.syzygy_type, format_deg(san.longitude), san.exact_datetime_utc
        );
    }
    println!("  Essential Dignities & Lilly Scores:");
    for d in &trad.planet_dignities {
        let status_str = format_dignity_status_tags(d, false, "None");
        println!(
            "    {:<8} : {:<22} | Score: {:+2} Ess, {:+2} Acc = {:+2} Total",
            d.planet.name(), status_str, d.essential_score, d.accidental_score, d.total_lilly_score
        );
    }
    if !trad.arabic_parts.is_empty() {
        println!("  Arabic Parts:");
        for part in &trad.arabic_parts {
            println!(
                "    {:<18} : {} (House {:02}, Ruler: {})",
                part.name, format_deg(part.longitude), part.house_number, part.ruler
            );
        }
    }
    if !trad.fixed_star_conjunctions.is_empty() {
        println!("  Fixed Star Conjunctions (Orb <= 1.5°):");
        for sc in &trad.fixed_star_conjunctions {
            let tag = if sc.is_qualified { "Qualified" } else { "Filtered" };
            println!(
                "    {} ☌ {} (Orb: {:.2}°, Lat: {:+.1}°, Mag: {:.2}, Nature: {}) [{}: {}]: {}",
                sc.star_name, sc.body_name, sc.orb, sc.star_latitude, sc.star_magnitude,
                sc.nature, tag, sc.qualification_reason, sc.meaning
            );
        }
    }
    println!();
}

fn print_predictive_today_summary(birth: &BirthCliArgs, output: &FortuneCalculationOutput) {
    let today = chrono::Utc::now().naive_utc().date();
    let natal_planet_tuples: Vec<(&str, f64)> = output
        .western
        .planets
        .iter()
        .map(|p| (p.name.as_str(), p.longitude))
        .collect();
    let natal_ctx = NatalPredictiveContext {
        birth_dt: birth.dt,
        location: birth.loc,
        timezone_id: None,
        ascendant: output.western.ascendant,
        midheaven: output.western.midheaven,
        planets: &natal_planet_tuples,
        true_obliquity_deg: Some(output.ephemeris.true_obliquity_deg),
    };
    let pred_target = PredictiveTarget {
        date: CalendarDate::new(today.year(), today.month(), today.day()),
        hour: Some(birth.dt.hour),
        minute: Some(birth.dt.minute),
        house_system: Some(vedaksha::astro::houses::HouseSystem::Regiomontanus),
    };
    let pred = calculate_predictive_suite(&natal_ctx, pred_target);

    println!("[3-C. Western Predictive Suite (Target: {today})]");
    println!(
        "  Annual Profection     : Age {}, Active House {:02} ({}), Lord: {}",
        pred.profection.target_age,
        pred.profection.profected_house,
        pred.profection.profected_sign_name,
        pred.profection.lord_of_the_year
    );
    println!(
        "  Solar Arc Directions  : Arc {:.4}° (Contacts: {})",
        pred.solar_arc.arc_degrees,
        pred.solar_arc.contacts.len()
    );
    for c in pred.solar_arc.contacts.iter().take(3) {
        println!("    -> {} {} {} (Orb: {:.2}°)", c.moving_body, c.aspect_type, c.natal_body, c.orb);
    }
    if let Some(ref sec) = pred.secondary_progression {
        println!(
            "  Secondary Progression : Progressed Date {}, Lunar Phase [{}]",
            sec.progressed_date_utc, sec.progressed_lunar_phase
        );
    }
    if let Some(ref sr) = pred.solar_return {
        println!(
            "  Solar Return (Current): Moment {} (Return ASC: {}, Return MC: {})",
            sr.return_date_utc, format_deg(sr.ascendant), format_deg(sr.midheaven)
        );
    }
    println!();
}

fn print_vedic_section(vedic: &VedicChart) {
    println!("[4. Vedic Astrology (Sidereal, Lahiri)]");
    println!("  Lagna (ASC) : {}", format_rashi(vedic.lagna_sign, vedic.lagna_sidereal % 30.0));
    println!("  Planets & Nakshatras:");
    for p in &vedic.planets {
        let retro = if p.is_retrograde { " [R]" } else { "" };
        println!(
            "    {:<8} : {} | Nakshatra: {:<14} Pada {} | Bhava {:02}{}",
            p.name,
            format_rashi(p.sign_index, p.sign_degree),
            p.nakshatra_name,
            p.nakshatra_pada,
            ((p.sign_index + 12 - vedic.lagna_sign) % 12) + 1,
            retro
        );
    }
    println!("  Divisional Charts (Vargas):");
    for div in [
        VargaDivision::D1, VargaDivision::D3, VargaDivision::D7,
        VargaDivision::D9, VargaDivision::D10, VargaDivision::D12,
    ] {
        if let Some(v_chart) = vedic.vargas.get(&div) {
            print!("    {:<18} (Lagna: {:<9}) -> ", div.title(), short_rashi_name(v_chart.lagna_sign as usize));
            for pl in &v_chart.placements {
                print!("{}:{} ", pl.planet_name, short_rashi_name(pl.sign_index as usize));
            }
            println!();
        }
    }
    println!("  Vimshottari Dasha (120-Year Timeline):");
    for md in &vedic.vimshottari_dashas {
        println!("    Maha Dasha: {:<8} (Antar sub-periods: {})", md.lord, md.sub_periods.len());
        for ad in &md.sub_periods {
            println!("      -> Antar Dasha: {:<8}", ad.lord);
        }
    }
    println!("============================================================");
}

fn main() {
    let args: Vec<String> = env::args().collect();
    if args.len() != 9 {
        print_usage_and_exit();
    }
    let birth = parse_required_birth_args(&args).unwrap_or_else(|err| {
        eprintln!("Error: {err}");
        std::process::exit(1);
    });

    let input = FortuneCalculationInput::new(birth.dt, birth.loc, birth.gender);
    let output = calculate_fortune(input).unwrap_or_else(|e| {
        eprintln!("Calculation failed: {e}");
        std::process::exit(1);
    });

    print_header_and_ephemeris(&birth, &output);
    print_saju_section(&output.saju);
    print_western_placements(&output.western);
    if let Some(ref trad) = output.western.traditional {
        print_western_traditional_summary(trad);
    }
    print_predictive_today_summary(&birth, &output);
    print_vedic_section(&output.vedic);
}
