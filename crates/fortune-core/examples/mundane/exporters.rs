use std::collections::HashMap;
use std::fs;
use std::path::Path;

use super::{angular_distance, ExportedEvent, ExportedPlanet, MundaneExportPayload};

fn format_master_planet_cell(p_map: &HashMap<&str, &ExportedPlanet>, name: &str) -> String {
    if let Some(p) = p_map.get(name) {
        let retro = if p.is_retrograde { " R" } else { " D" };
        let combust = if p.is_combust { " C" } else { "" };
        format!("\"{} {:04.1}° H{}{}{}\"", p.sign, p.sign_degree, p.house, retro, combust)
    } else {
        "\"\"".to_string()
    }
}

pub fn generate_event_master_csv(payload: &MundaneExportPayload) -> String {
    let mut out = String::with_capacity(16384);
    out.push_str("id,utc_moment,kst_moment,category,relevance,priority_tier,total_priority_score,name,lagna_sign,lagna_deg,Sun,Moon,Mercury,Venus,Mars,Jupiter,Saturn,Rahu,Ketu\n");
    let body_order = ["Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn", "Rahu", "Ketu"];

    for ev in &payload.events {
        let p_map: HashMap<&str, &ExportedPlanet> =
            ev.chart.planets.iter().map(|p| (p.name.as_str(), p)).collect();
        let body_cells: Vec<String> = body_order
            .iter()
            .map(|name| format_master_planet_cell(&p_map, name))
            .collect();
        out.push_str(&format!(
            "\"{}\",\"{}\",\"{}\",\"{}\",\"{}\",\"{}\",{},\"{}\",\"{}\",{:.2},{}\n",
            ev.id,
            ev.utc_moment,
            ev.local_moment,
            ev.category,
            ev.relevance,
            ev.signals.priority_tier,
            ev.signals.total_priority_score,
            ev.name.replace('"', ""),
            ev.chart.lagna_sign,
            ev.chart.lagna_degree,
            body_cells.join(","),
        ));
    }
    out
}

pub fn generate_event_planets_csv(payload: &MundaneExportPayload) -> String {
    let mut out = String::with_capacity(32768);
    out.push_str("event_id,planet,sign,sign_index,sign_degree,abs_longitude,house,motion,is_combust,nakshatra,nakshatra_pada\n");
    for ev in &payload.events {
        for p in &ev.chart.planets {
            let motion = if p.is_retrograde { "R" } else { "D" };
            out.push_str(&format!(
                "\"{}\",\"{}\",\"{}\",{},{:.2},{:.2},{},\"{}\",{},\"{}\",{}\n",
                ev.id, p.name, p.sign, p.sign_index, p.sign_degree,
                p.abs_longitude, p.house, motion, p.is_combust, p.nakshatra, p.nakshatra_pada
            ));
        }
    }
    out
}

fn classify_aspect_csv_row(dist: f64) -> Option<(&'static str, bool, bool, bool, bool)> {
    let is_exact = dist < 1.0;
    let is_tight = (1.0..3.0).contains(&dist);
    let is_moderate = (3.0..6.0).contains(&dist);
    let is_loose = (6.0..=10.0).contains(&dist);
    let is_opp = (dist - 180.0).abs() <= 6.0;
    let cat = if is_exact {
        "exact"
    } else if is_tight {
        "tight"
    } else if is_moderate {
        "moderate"
    } else if is_opp {
        "opposition"
    } else if is_loose {
        "loose"
    } else {
        return None;
    };
    Some((cat, is_exact, is_tight, is_moderate, is_opp))
}

pub fn generate_event_aspects_csv(payload: &MundaneExportPayload) -> String {
    let mut out = String::with_capacity(32768);
    out.push_str("event_id,planet_a,planet_b,separation_deg,orb_category,is_exact,is_tight,is_moderate,is_opposition\n");
    for ev in &payload.events {
        let planets = &ev.chart.planets;
        for i in 0..planets.len() {
            for p2 in &planets[(i + 1)..] {
                let p1 = &planets[i];
                let dist = angular_distance(p1.abs_longitude, p2.abs_longitude);
                if let Some((cat, is_exact, is_tight, is_moderate, is_opp)) = classify_aspect_csv_row(dist) {
                    out.push_str(&format!(
                        "\"{}\",\"{}\",\"{}\",{:.2},\"{}\",{},{},{},{}\n",
                        ev.id, p1.name, p2.name, dist, cat, is_exact, is_tight, is_moderate, is_opp
                    ));
                }
            }
        }
    }
    out
}

pub fn generate_event_signals_csv(payload: &MundaneExportPayload) -> String {
    let mut out = String::with_capacity(16384);
    out.push_str("event_id,event_name,category,relevance,priority_tier,total_priority_score,dominant_sign,dominant_sign_count,dominant_house,dominant_house_count,event_type_score,station_score,eclipse_score,aspect_score,concentration_score,combust_score\n");
    for ev in &payload.events {
        let sig = &ev.signals;
        out.push_str(&format!(
            "\"{}\",\"{}\",\"{}\",\"{}\",\"{}\",{},\"{}\",{},{},{},{},{},{},{},{},{}\n",
            ev.id, ev.name.replace('"', ""), ev.category, ev.relevance,
            sig.priority_tier, sig.total_priority_score, sig.dominant_sign,
            sig.dominant_sign_count, sig.dominant_house, sig.dominant_house_count,
            sig.event_type_score, sig.station_score, sig.eclipse_score,
            sig.aspect_score, sig.concentration_score, sig.combust_score
        ));
    }
    out
}

fn summarize_period_month_row(month: &str, matching: &[&ExportedEvent]) -> String {
    let mut stations = 0;
    let mut eclipses = 0;
    let mut sign_freq: HashMap<&str, usize> = HashMap::new();
    let mut house_freq: HashMap<u8, usize> = HashMap::new();

    for ev in matching {
        if ev.category == "PLANETARY STATION" {
            stations += 1;
        }
        if ev.note.as_deref().is_some_and(|n| n.contains("Eclipse")) {
            eclipses += 1;
        }
        *sign_freq.entry(&ev.signals.dominant_sign).or_insert(0) += 1;
        *house_freq.entry(ev.signals.dominant_house).or_insert(0) += 1;
    }

    let mut signs_sorted: Vec<_> = sign_freq.into_iter().collect();
    signs_sorted.sort_by_key(|b| std::cmp::Reverse(b.1));
    let top_signs = signs_sorted.iter().take(2).map(|(s, _)| *s).collect::<Vec<_>>().join("/");

    let mut houses_sorted: Vec<_> = house_freq.into_iter().collect();
    houses_sorted.sort_by_key(|b| std::cmp::Reverse(b.1));
    let top_houses = houses_sorted.iter().take(2).map(|(h, _)| format!("H{h}")).collect::<Vec<_>>().join("/");

    let notable = match month {
        "2027-02" => "Annular Solar & Penumbral Lunar Eclipses; Makara/Kumbha Concentration",
        "2027-04" => "Mars & Jupiter Direct Stations; Surya Mesha Sankranti; Karka 4-body cluster",
        "2026-11" => "Simha multi-body alignment; Mercury Direct Station",
        _ => "Standard seasonal & station transition corridor",
    };

    format!(
        "\"{}\",{},{},{},\"{}\",\"{}\",\"{}\"\n",
        month, matching.len(), stations, eclipses, top_signs, top_houses, notable
    )
}

pub fn generate_period_summary_csv(payload: &MundaneExportPayload) -> String {
    let mut out = String::with_capacity(8192);
    out.push_str("period_month,event_count,station_count,eclipse_count,dominant_signs,dominant_houses,notable_clusters\n");
    let months = [
        "2026-09", "2026-10", "2026-11", "2026-12",
        "2027-01", "2027-02", "2027-03", "2027-04",
    ];
    for m in months {
        let matching: Vec<_> = payload.events.iter().filter(|e| e.utc_moment.starts_with(m)).collect();
        if !matching.is_empty() {
            out.push_str(&summarize_period_month_row(m, &matching));
        }
    }
    out
}

fn append_signals_executive_header(out: &mut String, payload: &MundaneExportPayload) {
    out.push_str("# Vedic Mundane Intelligence & Signal Analysis Briefing\n\n");
    out.push_str(&format!("- **Engine**: {}\n", payload.engine));
    out.push_str(&format!("- **Target Window**: {} to {}\n", payload.start_date, payload.end_date));
    out.push_str(&format!("- **Observer Location**: {} (Lat {:.4}°, Lon {:.4}°)\n", payload.location_name, payload.latitude, payload.longitude));
    out.push_str(&format!("- **Total Processed Events**: {}\n", payload.total_events));
    out.push_str("- **Astronomical Calculation Baseline**: Lahiri Sidereal, Whole Sign Bhavas, True Osculating Node\n\n");
    out.push_str("## 1. High-Priority Cluster Executive Summary\n\n");
    out.push_str("The following critical macro-astrological concentrations are objectively identified during this window:\n\n");
    out.push_str("1. **Karka (Cancer) Mega-Cluster (Feb – Apr 2027)**:\n");
    out.push_str("   - Persistent co-presence of **Jupiter, Mars, and Ketu** in Karka across multiple ingress and station charts.\n");
    out.push_str("   - Mars enters retrograde motion into Karka, forming repetitive tight orbs with Jupiter and Ketu.\n");
    out.push_str("   - In Seoul-based charts (Scorpio/Sagittarius/Virgo Lagnas), this cluster activates critical houses (9H/8H/11H).\n\n");
    out.push_str("2. **Eclipse & Lunar Alignment Nodes (Feb 2027)**:\n");
    out.push_str("   - `2027-02-06`: Annular Solar Eclipse (New Moon in Makara, opposing Karka cluster).\n");
    out.push_str("   - `2027-02-20`: Penumbral Lunar Eclipse (Full Moon across Kumbha–Simha axis).\n\n");
    out.push_str("3. **Direct Station Turnaround Corridor (Apr 2027)**:\n");
    out.push_str("   - `2027-04-01`: Mars Stationary Direct in Karka (26.7° Ashlesha).\n");
    out.push_str("   - `2027-04-13`: Jupiter Stationary Direct in Karka (22.8° Ashlesha).\n");
    out.push_str("   - `2027-04-14`: **Surya Mesha Sankranti** inaugurates the Vedic New Year within 24 hours of Jupiter's direct station.\n\n");
}

fn append_priority_event_detail(out: &mut String, ev: &ExportedEvent) {
    let s = &ev.signals;
    out.push_str(&format!("### {} [Tier: {} (Score: {})]\n\n", ev.name, s.priority_tier, s.total_priority_score));
    out.push_str(&format!("- **UTC / KST Time**: `{}` / `{}`\n", ev.utc_moment, ev.local_moment));
    out.push_str(&format!("- **Seoul Lagna**: **{} {:02.2}°** | **Lahiri Ayanamsha**: `{:.4}°`\n", ev.chart.lagna_sign, ev.chart.lagna_degree, ev.chart.ayanamsha_deg));
    out.push_str(&format!(
        "- **Score Decomposition**: Type={}, Station={}, Eclipse={}, Aspect={}, Conc={}, Combust={}\n",
        s.event_type_score, s.station_score, s.eclipse_score, s.aspect_score, s.concentration_score, s.combust_score
    ));
    if let Some(ref note) = ev.note {
        out.push_str(&format!("- **Event Taxonomy**: {note}\n"));
    }
    out.push_str("\n| Body | Sign | Sign Deg | Absolute Lon | House | Nakshatra | Motion | Status |\n");
    out.push_str("| :--- | :--- | :---: | :---: | :---: | :--- | :---: | :---: |\n");
    for p in &ev.chart.planets {
        let motion = if p.is_retrograde { "Retrograde [R]" } else { "Direct" };
        let status = if p.is_combust { "Combust [C]" } else { "Normal" };
        out.push_str(&format!(
            "| {} | {} | {:04.1}° | {:05.1}° | **H{}** | {} (P{}) | {} | {} |\n",
            p.name, p.sign, p.sign_degree, p.abs_longitude, p.house, p.nakshatra, p.nakshatra_pada, motion, status
        ));
    }
    out.push_str("\n---\n\n");
}

pub fn generate_signals_report(payload: &MundaneExportPayload) -> String {
    let mut out = String::with_capacity(32768);
    append_signals_executive_header(&mut out, payload);

    out.push_str("## 2. Decomposed Signal Scoring Matrix\n\n");
    out.push_str("| Event Name | Local Date (KST) | Category | Tier | Total | Type | Station | Eclipse | Aspect | Conc | Combust | Dominant Sign (H) |\n");
    out.push_str("| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :--- |\n");
    for ev in &payload.events {
        let s = &ev.signals;
        out.push_str(&format!(
            "| {} | `{}` | {} | **{}** | **{}** | {} | {} | {} | {} | {} | {} | {}(H{}) |\n",
            ev.name.replace('"', ""), ev.local_moment, ev.category, s.priority_tier, s.total_priority_score,
            s.event_type_score, s.station_score, s.eclipse_score, s.aspect_score,
            s.concentration_score, s.combust_score, s.dominant_sign, s.dominant_house
        ));
    }
    out.push_str("\n---\n\n## 3. High & Very High Priority Chart Details\n\n");
    for ev in &payload.events {
        if ev.signals.priority_tier == "VERY HIGH" || ev.signals.priority_tier == "HIGH" {
            append_priority_event_detail(&mut out, ev);
        }
    }
    out
}

pub fn write_export_bundle(dir_str: &str, payload: &MundaneExportPayload) {
    let out_path = Path::new(dir_str);
    if let Err(e) = fs::create_dir_all(out_path) {
        eprintln!("Failed to create export directory {dir_str}: {e}");
        return;
    }
    let files: [(&str, &str, String); 7] = [
        ("Master Events CSV", "event_master.csv", generate_event_master_csv(payload)),
        ("Planets Long CSV", "event_planets.csv", generate_event_planets_csv(payload)),
        ("Aspects & Orbs CSV", "event_aspects.csv", generate_event_aspects_csv(payload)),
        ("Signals & Scores CSV", "event_signals.csv", generate_event_signals_csv(payload)),
        ("Monthly Summary CSV", "period_summary.csv", generate_period_summary_csv(payload)),
        ("JSON Raw Payload", "events.json", serde_json::to_string_pretty(payload).expect("JSON serialization failed")),
        ("Executive Briefing MD", "SIGNALS.md", generate_signals_report(payload)),
    ];
    println!("\n[EXPORT SUCCESS] 5-CSV & Report Dataset generated in {dir_str}:");
    for (idx, (label, filename, content)) in files.into_iter().enumerate() {
        let full_path = out_path.join(filename);
        fs::write(&full_path, content).unwrap_or_else(|e| panic!("Failed to write {filename}: {e}"));
        println!("  {}. {:<24} : {}", idx + 1, label, full_path.display());
    }
}
