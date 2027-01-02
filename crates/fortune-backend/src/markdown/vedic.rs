use fortune_core::celestial::{format_jd_date, longitude_to_sign_and_degree};
use fortune_core::vedic::RASHI_NAMES;
use fortune_core::{clamp_sign_degree_2dp, VargaDivision, VedicChart};

use super::VedicMarkdownOptions;

fn append_vedic_rasi_placements(out: &mut String, vedic: &VedicChart, is_prashna: bool) {
    let lagna_label = if is_prashna { "Prashna Lagna" } else { "Lagna" };
    let (_, lagna_deg) = longitude_to_sign_and_degree(vedic.lagna_sidereal);
    out.push_str(&format!("- Ayanamsha: {} ({:.4}°)\n", vedic.ayanamsha_name, vedic.ayanamsha_deg));
    out.push_str(&format!(
        "- {}: {:.2}° ({})\n",
        lagna_label,
        clamp_sign_degree_2dp(lagna_deg),
        RASHI_NAMES[vedic.lagna_sign as usize % 12]
    ));
    out.push_str("- D1 Rasi Placements:\n");
    for p in &vedic.planets {
        let rx = if p.is_retrograde { " [Rx]" } else { "" };
        let comb = if p.combustion.is_combust() {
            format!(" [{}]", p.combustion)
        } else {
            String::new()
        };
        out.push_str(&format!(
            "  * {}: {:.2}° (H{}, {} {:.2}°, {} Pada {}, Dignity: {}){}{}\n",
            p.name,
            p.sidereal_longitude,
            p.house,
            RASHI_NAMES[p.sign_index as usize % 12],
            clamp_sign_degree_2dp(p.sign_degree),
            p.nakshatra_name,
            p.nakshatra_pada,
            p.dignity,
            rx,
            comb
        ));
    }
}

fn append_panchanga_and_karakas(out: &mut String, vedic: &VedicChart, is_prashna: bool) {
    let pan = &vedic.panchanga;
    if !pan.tithi_name.is_empty() {
        out.push_str("- Panchanga (5 Limbs of Time):\n");
        out.push_str(&format!("  * Tithi: {} (#{}, {})\n", pan.tithi_name, pan.tithi_number, pan.paksha));
        out.push_str(&format!("  * Vara: {} (Lord: {})\n", pan.vara_name, pan.vara_lord));
        out.push_str(&format!("  * Nakshatra: {} Pada {} (Lord: {})\n", pan.nakshatra_name, pan.nakshatra_pada, pan.nakshatra_lord));
        out.push_str(&format!("  * Yoga: {}\n  * Karana: {}\n", pan.yoga_name, pan.karana_name));
    }
    if !is_prashna && !vedic.chara_karakas.is_empty() {
        out.push_str("- Jaimini Chara Karakas:\n");
        for ck in &vedic.chara_karakas {
            out.push_str(&format!("  * {}: {} ({:.2}°)\n", ck.karaka, ck.planet, clamp_sign_degree_2dp(ck.effective_degree)));
        }
    }
}

fn append_padas_and_drishti(out: &mut String, vedic: &VedicChart) {
    if !vedic.arudha_padas.is_empty() {
        out.push_str("- Arudha Padas (BPHS Ch. 29):\n");
        for ap in &vedic.arudha_padas {
            out.push_str(&format!("  * {} ({}): {} (H{} from Lagna)\n", ap.code, ap.name, ap.sign_name, ap.house_from_lagna));
        }
    }
    let notable_drishti: Vec<_> = vedic
        .drishti
        .iter()
        .filter(|d| !d.aspected_planets.is_empty() || d.aspect_offset != 7)
        .collect();
    if notable_drishti.is_empty() {
        return;
    }
    out.push_str("- Graha Drishti (Full Aspects incl. Special Bhava Aspects):\n");
    for d in notable_drishti {
        let targets = if d.aspected_planets.is_empty() {
            "Empty Bhava".to_string()
        } else {
            d.aspected_planets.join(", ")
        };
        out.push_str(&format!(
            "  * {} (H{}) -> {}th Drishti on H{} ({}): {}\n",
            d.from_planet,
            d.from_house,
            d.aspect_offset,
            d.target_house,
            RASHI_NAMES[d.target_sign as usize % 12],
            targets
        ));
    }
}

fn append_ashtakavarga(out: &mut String, vedic: &VedicChart) {
    if vedic.ashtakavarga.total_bindus == 0 {
        return;
    }
    out.push_str("- Ashtakavarga (Sarvashtakavarga & Bhinna Totals):\n");
    let sav_parts: Vec<String> = vedic
        .ashtakavarga
        .sarva
        .iter()
        .enumerate()
        .map(|(idx, &pts)| format!("{}: {}", RASHI_NAMES[idx], pts))
        .collect();
    out.push_str(&format!(
        "  * Sarvashtakavarga (Total {}): {}\n",
        vedic.ashtakavarga.total_bindus,
        sav_parts.join(", ")
    ));
    for row in &vedic.ashtakavarga.bhinna {
        out.push_str(&format!("  * Bhinna {} (Total {}): {:?}\n", row.planet, row.total, row.bindus));
    }
}

fn append_vedic_indicators(out: &mut String, vedic: &VedicChart, is_prashna: bool) {
    append_panchanga_and_karakas(out, vedic, is_prashna);
    append_padas_and_drishti(out, vedic);
    if !is_prashna {
        append_ashtakavarga(out, vedic);
    }
}

fn format_varga_placement(division: VargaDivision, p: &fortune_core::VargaPlacement) -> String {
    let p_sign = RASHI_NAMES[p.sign_index as usize % 12];
    if division == VargaDivision::D1 {
        format!("{}: H{} {} {:.2}°", p.planet_name, p.house, p_sign, clamp_sign_degree_2dp(p.sign_degree))
    } else {
        format!("{}: H{} {}", p.planet_name, p.house, p_sign)
    }
}

fn append_vedic_vargas(out: &mut String, vedic: &VedicChart, is_prashna: bool) {
    out.push_str("- Divisional Charts (Vargas):\n");
    for (&division, v) in &vedic.vargas {
        if is_prashna && !matches!(division, VargaDivision::D1 | VargaDivision::D3 | VargaDivision::D9) {
            continue;
        }
        out.push_str(&format!("  * {}: Lagna {}\n", division.title(), RASHI_NAMES[v.lagna_sign as usize % 12]));
        let placements: Vec<String> = v
            .placements
            .iter()
            .map(|p| format_varga_placement(division, p))
            .collect();
        if !placements.is_empty() {
            out.push_str(&format!("    - Placements: {}\n", placements.join(", ")));
        }
    }
}

fn append_vedic_dasha(out: &mut String, vedic: &VedicChart) {
    let offset_days = vedic.utc_offset_hours / 24.0;
    out.push_str("- Vimshottari Dasha Sequence:\n");
    for d in &vedic.vimshottari_dashas {
        out.push_str(&format!(
            "  * Mahadasha {}: {} ~ {}\n",
            d.lord,
            format_jd_date(d.start_jd + offset_days),
            format_jd_date(d.end_jd + offset_days)
        ));
        for sub in &d.sub_periods {
            out.push_str(&format!(
                "    - Antardasha {}: {} ~ {}\n",
                sub.lord,
                format_jd_date(sub.start_jd + offset_days),
                format_jd_date(sub.end_jd + offset_days)
            ));
        }
    }
}

pub(crate) fn append_vedic_details_with_options(
    out: &mut String,
    vedic: &VedicChart,
    is_prashna: bool,
    opts: VedicMarkdownOptions,
) {
    let include_dasha = !is_prashna && opts.include_dasha;
    if !(opts.include_rasi || opts.include_indicators || opts.include_vargas || include_dasha) {
        return;
    }
    let heading = if is_prashna {
        "## 2. Prashna Chart Placements (Vedic Sidereal)\n"
    } else {
        "## 2. 라시 차트 및 분점도 (Vedic Sidereal & Vargas)\n"
    };
    out.push_str(heading);

    if opts.include_rasi {
        append_vedic_rasi_placements(out, vedic, is_prashna);
    }
    if opts.include_indicators {
        append_vedic_indicators(out, vedic, is_prashna);
    }
    if opts.include_vargas {
        append_vedic_vargas(out, vedic, is_prashna);
    }
    if include_dasha {
        append_vedic_dasha(out, vedic);
    }
    out.push('\n');
}
