//! Western Tropical Placements, Hellenistic (Vettius Valens), and Medieval (William Lilly) Markdown formatters.

use fortune_core::celestial::{longitude_to_sign_and_degree, ZODIAC_SIGNS};
use fortune_core::western::aspects::TraditionalAspect;
use fortune_core::western::fixed_stars::FixedStarConjunction;
use fortune_core::western::{HellenisticData, WesternTradition, WesternTraditionalData};
use fortune_core::{WesternChart, WesternHouseSystem};

use super::WesternMarkdownOptions;

fn zodiac_sign_name(idx: impl Into<usize>) -> &'static str {
    ZODIAC_SIGNS[idx.into() % 12]
}

fn aspect_motion_label(is_applying: bool) -> &'static str {
    if is_applying { "Applying" } else { "Separating" }
}

fn append_traditional_aspect_lines(
    out: &mut String,
    heading: &str,
    aspects: &[TraditionalAspect],
    include_max_orb: bool,
) {
    if aspects.is_empty() {
        return;
    }
    out.push_str(&format!("\n### {heading}\n"));
    for ta in aspects {
        let partile = if ta.is_partile { " [Partile]" } else { "" };
        let dyn_str = aspect_motion_label(ta.is_applying);
        if include_max_orb {
            out.push_str(&format!(
                "- {} - {}: {} (Orb: {:.2}° / Max: {:.2}°){}, {}\n",
                ta.planet1, ta.planet2, ta.aspect_type, ta.orb, ta.max_allowed_orb, partile, dyn_str
            ));
        } else {
            out.push_str(&format!(
                "- {} - {}: {} (Orb: {:.2}°){}, {}\n",
                ta.planet1, ta.planet2, ta.aspect_type, ta.orb, partile, dyn_str
            ));
        }
    }
}

fn append_fixed_star_conjunctions(out: &mut String, conjunctions: &[FixedStarConjunction]) {
    let qualified: Vec<&FixedStarConjunction> = conjunctions.iter().filter(|sc| sc.is_qualified).collect();
    if qualified.is_empty() {
        return;
    }
    out.push_str("\n### Fixed Star Conjunctions\n");
    for sc in qualified {
        let vis = if sc.is_visible { "Visible" } else { "Below Horizon" };
        out.push_str(&format!(
            "- {} ☌ {} (Orb: {:.2}°, Lat: {:+.1}°, Mag: {:.2}, Nature: {}) [Qualified: {}] [{} (Culm: {:+.1}°)]: {}\n",
            sc.star_name, sc.body_name, sc.orb, sc.star_latitude, sc.star_magnitude,
            sc.nature, sc.qualification_reason, vis, sc.max_altitude, sc.meaning
        ));
    }
}

fn append_prenatal_syzygy(
    out: &mut String,
    san_opt: &Option<fortune_core::western::syzygy::PrenatalSyzygy>,
    as_subheading: bool,
) {
    let Some(san) = san_opt else {
        return;
    };
    let sign = zodiac_sign_name(san.sign_index);
    if as_subheading {
        out.push_str(&format!(
            "\n### Prenatal Syzygy (SAN)\n- Type: {}, Longitude: {:.2}° ({}), Moment: {}\n",
            san.syzygy_type, san.longitude, sign, san.exact_datetime_utc
        ));
    } else {
        out.push_str(&format!(
            "- Prenatal Syzygy (SAN): {} at {:.2}° ({}) on {}\n",
            san.syzygy_type, san.longitude, sign, san.exact_datetime_utc
        ));
    }
}

fn append_house_cusps(out: &mut String, western: &WesternChart, is_whole_sign: bool) {
    if is_whole_sign {
        out.push_str("- House Signs (Whole Sign Houses):\n");
        let mc_h = fortune_core::western::determine_house(western.midheaven, &western.house_cusps);
        for (i, &cusp) in western.house_cusps.iter().enumerate() {
            let (sign_idx_u8, _) = longitude_to_sign_and_degree(cusp);
            let sign_idx = usize::from(sign_idx_u8);
            let ruler = fortune_core::western::dignity::DOMICILE_RULERS[sign_idx].name();
            let mc_tag = if (i + 1) as u8 == mc_h { " [MC Location]" } else { "" };
            out.push_str(&format!("  * House {:02}{}: {} (Ruler: {})\n", i + 1, mc_tag, ZODIAC_SIGNS[sign_idx], ruler));
        }
        return;
    }

    out.push_str("- House Cusps (12 Cusps):\n");
    for (i, &cusp) in western.house_cusps.iter().enumerate() {
        let (sign_idx_u8, sign_deg) = longitude_to_sign_and_degree(cusp);
        let sign_idx = usize::from(sign_idx_u8);
        let tag = match i + 1 { 1 => " (ASC)", 4 => " (IC)", 7 => " (DSC)", 10 => " (MC)", _ => "" };
        out.push_str(&format!("  * House {:02}{}: {:.2}° ({})\n", i + 1, tag, sign_deg, ZODIAC_SIGNS[sign_idx]));
    }
}

fn append_hellenistic_angles(out: &mut String, h: &HellenisticData) {
    out.push_str("### Independent Angles & Planetary Action Points\n");
    let mc_note = if h.angles.is_mc_in_10th {
        "House 10 (Culmination)".to_string()
    } else {
        format!("House {:02} (Special Action Point)", h.angles.midheaven_house)
    };
    out.push_str(&format!("- Ascendant (ASC): {:.2}° ({})\n", h.angles.ascendant_degree, zodiac_sign_name(h.angles.ascendant_sign)));
    out.push_str(&format!("- Midheaven (MC): {:.2}° ({}) - {}\n", h.angles.midheaven_degree, zodiac_sign_name(h.angles.midheaven_sign), mc_note));
}

fn append_hellenistic_conditions_table(out: &mut String, h: &HellenisticData) {
    out.push_str("\n### Qualitative Planet Conditions, Egyptian Bounds & Dorothean Triplicity\n");
    out.push_str("| Planet | Status | House | Bound Ruler | Triplicity (Day/Night/Part) | In Triplicity | Lord of ASC |\n");
    out.push_str("| :--- | :--- | :---: | :---: | :---: | :---: | :---: |\n");
    for pc in &h.planet_conditions {
        let bound = if pc.bound_ruler.is_empty() { "-" } else { pc.bound_ruler.as_str() };
        let trip = if pc.triplicity_day_ruler.is_empty() {
            "-".to_string()
        } else {
            format!("{}/{}/{}", pc.triplicity_day_ruler, pc.triplicity_night_ruler, pc.triplicity_participating_ruler)
        };
        let in_trip = if pc.is_in_triplicity { "Yes" } else { "-" };
        let lord_asc = if pc.is_ruler_of_asc { "Yes" } else { "-" };
        out.push_str(&format!(
            "| **{}** | {} | H{:02} | {} | {} | {} | {} |\n",
            pc.name, pc.condition_label, pc.house_number, bound, trip, in_trip, lord_asc
        ));
    }
}

fn append_lot_entries(out: &mut String, heading: &str, entries: &[fortune_core::western::parts::ArabicPart], pad_house: bool) {
    if entries.is_empty() {
        return;
    }
    out.push_str(&format!("\n### {}\n", heading));
    for item in entries {
        let sign = zodiac_sign_name(item.sign_index);
        let h_str = if pad_house {
            format!("House {:02}", item.house_number)
        } else {
            format!("House {}", item.house_number)
        };
        out.push_str(&format!("- {}: {:.2}° ({}) - {} (Ruler: {})\n", item.name, item.longitude, sign, h_str, item.ruler));
    }
}

fn append_hellenistic_aspects(out: &mut String, h: &HellenisticData) {
    append_traditional_aspect_lines(out, "Sign-Based Aspects & Degree Contacts", &h.aspects, false);
}

fn append_hellenistic_details(out: &mut String, h: &HellenisticData, opts: WesternMarkdownOptions) {
    let has_any = opts.include_dignities
        || opts.include_parts
        || opts.include_dynamic_aspects
        || opts.include_moon
        || opts.include_stars;
    if !has_any {
        return;
    }
    out.push_str("## 3. Hellenistic Traditional Analysis (Whole Sign)\n");
    append_hellenistic_angles(out, h);
    if opts.include_dignities {
        append_hellenistic_conditions_table(out, h);
    }
    if opts.include_parts {
        append_lot_entries(out, "Hellenistic Lots (Vettius Valens)", &h.lots, true);
    }
    if opts.include_dynamic_aspects {
        append_hellenistic_aspects(out, h);
    }
    if opts.include_moon || opts.include_parts {
        append_prenatal_syzygy(out, &h.prenatal_syzygy, true);
    }
    if opts.include_stars {
        append_fixed_star_conjunctions(out, &h.fixed_star_conjunctions);
    }
    out.push('\n');
}

fn append_medieval_dignities(out: &mut String, trad: &WesternTraditionalData) {
    out.push_str("\n### Essential & Accidental Dignities\n");
    out.push_str("| Planet | Longitude | House | Dignity Status | Essential | Accidental | Total Score |\n");
    out.push_str("| :--- | :--- | :---: | :--- | :---: | :---: | :---: |\n");
    for d in &trad.planet_dignities {
        let flags = [
            (d.is_in_domicile, "Domicile (+5)"), (d.is_in_exaltation, "Exaltation (+4)"),
            (d.is_in_triplicity, "Triplicity (+3)"), (d.is_in_term, "Term (+2)"),
            (d.is_in_face, "Face (+1)"), (d.is_in_detriment, "Detriment (-5)"),
            (d.is_in_fall, "Fall (-4)"), (d.is_peregrine, "Peregrine (-5)"),
        ];
        let mut status: Vec<&str> = flags.iter().filter_map(|&(ok, lbl)| ok.then_some(lbl)).collect();
        if status.is_empty() {
            status.push("Neutral");
        }
        out.push_str(&format!(
            "| {} | {:.2}° | H{} | {} | {:+} | {:+} | **{:+}** |\n",
            d.planet.name(), d.longitude, d.house_number, status.join(", "),
            d.essential_score, d.accidental_score, d.total_lilly_score
        ));
    }
    if trad.cusp_dignities.is_empty() {
        return;
    }
    out.push_str("\n### House Cusp Dignities & Almutens\n| House | Cusp Degree | Domicile | Exaltation | Triplicity | Term | Face | Almuten (Score) |\n| :---: | :--- | :--- | :--- | :--- | :--- | :--- | :--- |\n");
    for cd in &trad.cusp_dignities {
        out.push_str(&format!(
            "| H{:02} | {:.2}° ({}) | {} | {} | {} | {} | {} | **{}** ({}) |\n",
            cd.house_number, cd.sign_degree, zodiac_sign_name(cd.sign_index),
            cd.domicile, cd.exaltation.as_deref().unwrap_or("-"),
            cd.triplicity, cd.term, cd.face, cd.almuten, cd.almuten_score
        ));
    }
}

fn append_medieval_receptions_and_antiscia(
    out: &mut String,
    trad: &WesternTraditionalData,
    is_horary: bool,
) {
    if !trad.mutual_receptions.is_empty() {
        out.push_str("\n### Mutual Receptions\n");
        for mr in &trad.mutual_receptions {
            out.push_str(&format!("- [{}] {}\n", mr.reception_type, mr.description));
        }
    }
    if is_horary {
        append_horary_perfection(out, &trad.perfection);
    }
    if !trad.antiscia.is_empty() {
        out.push_str("\n### Antiscia & Contra-Antiscia (Solstice Reflection)\n");
        for a in &trad.antiscia {
            out.push_str(&format!(
                "- {}: Antiscion {:.2}° ({}) | Contra-Antiscion {:.2}°\n",
                a.body_name, a.antiscion_degree, zodiac_sign_name(a.antiscion_sign_index), a.contra_antiscion_longitude
            ));
        }
    }
}

fn append_horary_perfection(out: &mut String, perf: &fortune_core::western::reception::PerfectionReport) {
    if perf.translation_of_light.is_empty() && perf.collection_of_light.is_empty() && perf.besiegement.is_empty() {
        return;
    }
    out.push_str("\n### Horary Perfection & Besiegement\n");
    for tol in &perf.translation_of_light {
        out.push_str(&format!("- [Translation of Light] {}\n", tol));
    }
    for col in &perf.collection_of_light {
        out.push_str(&format!("- [Collection of Light] {}\n", col));
    }
    for bsg in &perf.besiegement {
        out.push_str(&format!("- [Besiegement] {}\n", bsg));
    }
}

fn append_medieval_hours(out: &mut String, trad: &WesternTraditionalData, is_horary: bool) {
    let ph = &trad.planetary_hours;
    if is_horary {
        let rad = if ph.is_radical { "Radical" } else { "Non-radical" };
        out.push_str(&format!(
            "- Planetary Hours: Day of {}, Hour of {} (Radicality: {} - {})\n",
            ph.day_ruler, ph.hour_ruler, rad, ph.radicality_reason
        ));
        if !ph.considerations.is_empty() {
            out.push_str("- Considerations Before Judgment:\n");
            for c in &ph.considerations {
                out.push_str(&format!("  * {}\n", c));
            }
        }
    } else {
        let span = if ph.is_day_hour { "Day" } else { "Night" };
        out.push_str(&format!(
            "- Planetary Hours: Day of {}, Hour of {} (Hour {}, {})\n",
            ph.day_ruler, ph.hour_ruler, ph.hour_number, span
        ));
    }
}

fn append_medieval_moon(out: &mut String, trad: &WesternTraditionalData, is_horary: bool) {
    let mc = &trad.moon_condition;
    if is_horary {
        let voc = if mc.is_void_of_course { "Void of Course" } else { "None" };
        let vc = if mc.is_via_combusta { "Via Combusta (15° Lib - 15° Sco)" } else { "None" };
        out.push_str(&format!("- Moon Condition: Phase [{}], VOC [{}], Via Combusta [{}]\n", mc.lunar_phase_name, voc, vc));
        if let Some(ref next_asp) = mc.next_applying_aspect {
            out.push_str(&format!("  * Next Applying Aspect: {}\n", next_asp));
        }
    } else {
        out.push_str(&format!("- Moon Condition: Phase [{}]\n", mc.lunar_phase_name));
    }
    append_prenatal_syzygy(out, &trad.prenatal_syzygy, false);
}

fn append_medieval_dynamic_aspects(out: &mut String, trad: &WesternTraditionalData) {
    append_traditional_aspect_lines(
        out,
        "Traditional Dynamic Aspects (Applying / Separating, Moiety Orb)",
        &trad.traditional_aspects,
        true,
    );
}

fn append_medieval_details(
    out: &mut String,
    trad: &WesternTraditionalData,
    is_horary: bool,
    opts: WesternMarkdownOptions,
) {
    let any_medieval = opts.include_hours || opts.include_moon || opts.include_dignities
        || opts.include_dynamic_aspects || opts.include_receptions || opts.include_stars || opts.include_parts;
    if !any_medieval {
        return;
    }
    out.push_str("## 3. Medieval Traditional Analysis (Regiomontanus)\n");
    if opts.include_hours {
        append_medieval_hours(out, trad, is_horary);
    }
    if opts.include_moon {
        append_medieval_moon(out, trad, is_horary);
    }
    if opts.include_dignities {
        append_medieval_dignities(out, trad);
    }
    if opts.include_dynamic_aspects {
        append_medieval_dynamic_aspects(out, trad);
    }
    if opts.include_stars {
        append_fixed_star_conjunctions(out, &trad.fixed_star_conjunctions);
    }
    if opts.include_receptions {
        append_medieval_receptions_and_antiscia(out, trad, is_horary);
    }
    if opts.include_parts {
        append_lot_entries(out, "Arabic Parts", &trad.arabic_parts, false);
    }
    out.push('\n');
}

fn append_western_placements(out: &mut String, western: &WesternChart, is_whole_sign: bool) {
    let (asc_sign, _) = longitude_to_sign_and_degree(western.ascendant);
    let (mc_sign, _) = longitude_to_sign_and_degree(western.midheaven);
    let mc_desc = if is_whole_sign {
        let mc_h = fortune_core::western::determine_house(western.midheaven, &western.house_cusps);
        format!(" [Located in House {:02}]", mc_h)
    } else {
        String::new()
    };
    out.push_str(&format!("- Ascendant (ASC): {:.2}° ({})\n", western.ascendant, ZODIAC_SIGNS[usize::from(asc_sign)]));
    out.push_str(&format!("- Midheaven (MC): {:.2}° ({}){}\n", western.midheaven, ZODIAC_SIGNS[usize::from(mc_sign)], mc_desc));
    out.push_str(&format!("- House System: {}\n", western.house_system.display_name()));
    append_house_cusps(out, western, is_whole_sign);

    out.push_str("- Planetary Placements:\n");
    for p in &western.planets {
        let rx = if p.is_retrograde { " [Rx]" } else { "" };
        out.push_str(&format!(
            "  * {}: {:.2}° ({}) - House {}{} (Speed: {:+0.2}°/day)\n",
            p.name, p.longitude, zodiac_sign_name(p.sign_index), p.house_number, rx, p.speed
        ));
    }
    out.push_str("- Lunar Nodes:\n");
    for n in &western.nodes {
        out.push_str(&format!(
            "  * {}: {:.2}° ({}) - House {}\n",
            n.name, n.longitude, zodiac_sign_name(n.sign_index), n.house_number
        ));
    }
}

fn append_western_major_aspects(out: &mut String, western: &WesternChart) {
    out.push_str("- Major Aspects:\n");
    if western.aspects.is_empty() {
        out.push_str("  * No major aspects within orb\n");
        return;
    }
    for a in &western.aspects {
        out.push_str(&format!(
            "  * {} - {}: {} (Orb: {:.2}°, {})\n",
            a.planet1,
            a.planet2,
            a.aspect_type,
            a.orb,
            aspect_motion_label(a.is_applying)
        ));
    }
}

pub(crate) fn append_western_details_with_options(
    out: &mut String,
    western: &WesternChart,
    is_horary: bool,
    opts: WesternMarkdownOptions,
) {
    let is_whole_sign = western.house_system == WesternHouseSystem::WholeSign;
    if opts.include_planets || opts.include_aspects {
        out.push_str("## 2. Celestial Placements & House Cusps\n");
        if opts.include_planets {
            append_western_placements(out, western, is_whole_sign);
        }
        if opts.include_aspects {
            append_western_major_aspects(out, western);
        }
        out.push('\n');
    }

    match western.tradition {
        WesternTradition::Hellenistic => {
            if let Some(ref h) = western.hellenistic {
                append_hellenistic_details(out, h, opts);
            }
        }
        WesternTradition::Medieval => {
            if let Some(ref trad) = western.traditional {
                append_medieval_details(out, trad, is_horary, opts);
            }
        }
    }
}
