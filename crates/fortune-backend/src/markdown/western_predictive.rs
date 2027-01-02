//! Predictive Western Astrology Markdown formatters (Profection, Returns, Progressions, Transits, Directions).

use fortune_core::celestial::longitude_to_sign_and_degree;
use fortune_core::western::predictive::{
    PredictiveAspect, PredictiveSuite, PREDICTIVE_CONTACT_ORB_DEG, TRANSIT_MAX_ORB_DEG,
};

use super::{zodiac_sign_name, WesternMarkdownOptions};

fn append_profection(out: &mut String, suite: &PredictiveSuite) {
    let prof = &suite.profection;
    let occ_str = if prof.active_natal_planets.is_empty() {
        "None".to_string()
    } else {
        prof.active_natal_planets.join(", ")
    };
    out.push_str(&format!(
        "\n### Annual Profection\n- Target Year: {} (Age {})\n- Profected House: House {:02} ({})\n- Lord of the Year (Time Lord): {}\n- Natal Occupants in Profected House: {}\n",
        prof.target_year, prof.target_age, prof.profected_house, prof.profected_sign_name, prof.lord_of_the_year, occ_str
    ));
}

fn append_predictive_returns(out: &mut String, suite: &PredictiveSuite) {
    if suite.planetary_returns.is_empty() {
        return;
    }
    out.push_str("\n### Solar & Planetary Returns\n");
    for ret in &suite.planetary_returns {
        let (asc_idx, _) = longitude_to_sign_and_degree(ret.ascendant);
        let (mc_idx, _) = longitude_to_sign_and_degree(ret.midheaven);
        let asc_sign = zodiac_sign_name(asc_idx);
        let mc_sign = zodiac_sign_name(mc_idx);
        out.push_str(&format!(
            "- **{} Return ({})**: Exact Moment `{}` | Return ASC {:.2}° ({}), Return MC {:.2}° ({})\n",
            ret.return_body, ret.target_year, ret.return_date_utc, ret.ascendant, asc_sign, ret.midheaven, mc_sign
        ));
        let pl_items: Vec<String> = ret
            .return_planets
            .iter()
            .map(|p| {
                let h_num = fortune_core::western::determine_house(p.progressed_longitude, &ret.house_cusps);
                let rx = if p.is_retrograde { " Rx" } else { "" };
                format!("{}: {:.2}° {} (H{:02}{})", p.name, p.sign_degree, zodiac_sign_name(p.sign_index), h_num, rx)
            })
            .collect();
        if !pl_items.is_empty() {
            out.push_str(&format!("  * Return Placements: {}\n", pl_items.join(", ")));
        }
        if !ret.natal_aspects.is_empty() {
            let asp_items: Vec<String> = ret
                .natal_aspects
                .iter()
                .map(|a| format!("Return {} {} Natal {} (Orb {:.2}°)", a.return_point, a.aspect_type, a.natal_point, a.orb))
                .collect();
            out.push_str(&format!("  * Return-to-Natal Aspects: {}\n", asp_items.join(", ")));
        }
    }
}

fn append_predictive_contact_lines(
    out: &mut String,
    section_label: &str,
    moving_prefix: &str,
    contacts: &[PredictiveAspect],
) {
    if contacts.is_empty() {
        return;
    }
    out.push_str(&format!("- {section_label} (Orb ≤ {PREDICTIVE_CONTACT_ORB_DEG:.1}°):\n"));
    for c in contacts {
        out.push_str(&format!(
            "  * {moving_prefix} {} {} Natal {} (Orb: {:.2}°)\n",
            c.moving_body, c.aspect_type, c.natal_body, c.orb
        ));
    }
}

fn append_solar_arc_and_progressions(out: &mut String, suite: &PredictiveSuite) {
    out.push_str(&format!("\n### Solar Arc Directions (Arc Offset: +{:.2}°)\n", suite.solar_arc.arc_degrees));
    for p in &suite.solar_arc.directed_planets {
        out.push_str(&format!(
            "- SA {}: {:.2}° ({}) [Natal: {:.2}°]\n",
            p.name, p.sign_degree, zodiac_sign_name(p.sign_index), p.natal_longitude
        ));
    }
    append_predictive_contact_lines(out, "Solar Arc Contacts", "SA", &suite.solar_arc.contacts);

    let Some(ref sp) = suite.secondary_progression else {
        return;
    };
    out.push_str(&format!(
        "\n### Secondary Progressions (Ephemeris Date: {}, Phase: {})\n",
        sp.progressed_date_utc, sp.progressed_lunar_phase
    ));
    for p in &sp.planets {
        let rx = if p.is_retrograde { " [Rx]" } else { "" };
        out.push_str(&format!(
            "- Progressed {}: {:.2}° ({}){}\n",
            p.name, p.sign_degree, zodiac_sign_name(p.sign_index), rx
        ));
    }
    append_predictive_contact_lines(out, "Progressed-to-Natal Contacts", "Progressed", &sp.contacts);
}

fn append_transits_and_directions(out: &mut String, suite: &PredictiveSuite) {
    if !suite.transits.is_empty() {
        out.push_str(&format!("\n### Active Transits to Natal (Orb ≤ {:.1}°)\n", TRANSIT_MAX_ORB_DEG));
        for t in &suite.transits {
            out.push_str(&format!("- Transit {} ({:.2}°) {} Natal {} ({:.2}°) (Orb: {:.2}°)\n", t.transiting_planet, t.transiting_longitude, t.aspect_type, t.natal_planet, t.natal_longitude, t.orb));
        }
    }
    if !suite.primary_directions.is_empty() {
        out.push_str("\n### Primary Directions (Naibod Key)\n");
        for pd in &suite.primary_directions {
            out.push_str(&format!(
                "- {} {} {} (Arc: {:.2}°, Age: {:.1})\n",
                pd.promittor, pd.display_aspect_label(), pd.significator, pd.direction_arc_deg, pd.realization_age
            ));
        }
    }
}

pub fn append_western_predictive_details_with_options(
    out: &mut String,
    suite: &PredictiveSuite,
    opts: WesternMarkdownOptions,
) {
    let has_any = opts.include_profection
        || opts.include_returns
        || opts.include_progressions
        || opts.include_transits_directions;
    if !has_any {
        return;
    }
    out.push_str(&format!(
        "## 4. Predictive Astrology Analysis (Target: {:04}-{:02}-{:02} {:02}:{:02}, Age {})\n",
        suite.target_year, suite.target_month, suite.target_day, suite.target_hour, suite.target_minute, suite.age
    ));
    if opts.include_profection {
        append_profection(out, suite);
    }
    if opts.include_returns {
        append_predictive_returns(out, suite);
    }
    if opts.include_progressions {
        append_solar_arc_and_progressions(out, suite);
    }
    if opts.include_transits_directions {
        append_transits_and_directions(out, suite);
    }
    out.push('\n');
}

pub fn append_western_predictive_details(out: &mut String, suite: &PredictiveSuite) {
    append_western_predictive_details_with_options(out, suite, WesternMarkdownOptions::default());
}
