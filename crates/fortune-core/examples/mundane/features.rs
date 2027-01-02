use std::collections::HashMap;

use fortune_core::ephemeris::compute_ephemeris;
use fortune_core::vedic::{calculate_vedic, VedicChart};
use vedaksha::math::angle::normalize_degrees;

use super::{
    angular_distance, normalize_placement_display, AstronomicalEvent, ConjunctionSignal,
    EventCategory, EventSignals, ExportedChart, ExportedEvent, ExportedPlanet, ResolvedUtcTime,
    StelliumSignal, RASHI_NAMES,
};

fn is_planet_combust(name: &str, dist_from_sun: f64) -> bool {
    match name {
        "Mercury" => dist_from_sun < 14.0,
        "Venus" => dist_from_sun < 10.0,
        "Mars" => dist_from_sun < 17.0,
        "Jupiter" => dist_from_sun < 11.0,
        "Saturn" => dist_from_sun < 15.0,
        _ => false,
    }
}

fn build_exported_planets(vedic: &VedicChart, lagna_sign_idx: u8) -> Vec<ExportedPlanet> {
    let sun_abs_lon = vedic
        .planets
        .iter()
        .find(|p| p.name == "Sun")
        .map(|p| {
            let (s_idx, s_deg) = normalize_placement_display(p.sign_index, p.sign_degree);
            f64::from(s_idx) * 30.0 + s_deg
        })
        .unwrap_or(0.0);

    vedic
        .planets
        .iter()
        .map(|p| {
            let (s_idx, s_deg) = normalize_placement_display(p.sign_index, p.sign_degree);
            let abs_lon = normalize_degrees(f64::from(s_idx) * 30.0 + s_deg);
            let house = ((s_idx + 12 - lagna_sign_idx) % 12) + 1;
            let dist_from_sun = angular_distance(abs_lon, sun_abs_lon);
            ExportedPlanet {
                name: p.name.clone(),
                sign: RASHI_NAMES[s_idx as usize].to_string(),
                sign_index: s_idx,
                sign_degree: s_deg,
                abs_longitude: abs_lon,
                house,
                nakshatra: p.nakshatra_name.clone(),
                nakshatra_pada: p.nakshatra_pada,
                is_retrograde: p.is_retrograde,
                is_combust: is_planet_combust(&p.name, dist_from_sun),
            }
        })
        .collect()
}

fn scan_pairwise_aspects(
    planets: &[ExportedPlanet],
) -> (u32, Vec<ConjunctionSignal>, Vec<String>) {
    let mut conjunctions = Vec::new();
    let mut oppositions = Vec::new();
    let mut aspect_score = 0;

    for i in 0..planets.len() {
        let p1 = &planets[i];
        for p2 in &planets[(i + 1)..] {
            let dist = angular_distance(p1.abs_longitude, p2.abs_longitude);
            if dist <= 10.0 {
                let (tier, sc) = if dist < 1.0 {
                    ("exact", 3)
                } else if dist < 3.0 {
                    ("tight", 2)
                } else if dist < 6.0 {
                    ("moderate", 1)
                } else {
                    ("loose", 0)
                };
                aspect_score += sc;
                conjunctions.push(ConjunctionSignal {
                    body1: p1.name.clone(),
                    body2: p2.name.clone(),
                    distance_deg: (dist * 10.0).round() / 10.0,
                    orb_tier: tier.to_string(),
                });
            } else if (dist - 180.0).abs() <= 6.0 {
                let diff_opp = (dist - 180.0).abs();
                aspect_score += if diff_opp <= 2.0 { 2 } else { 1 };
                oppositions.push(format!("{} vs {} ({:.1}°)", p1.name, p2.name, diff_opp));
            }
        }
    }
    (aspect_score, conjunctions, oppositions)
}

struct ConcentrationStats {
    dominant_sign: String,
    dominant_sign_count: usize,
    dominant_house: u8,
    dominant_house_count: usize,
    concentration_score: u32,
    stelliums: Vec<StelliumSignal>,
    combust_planets: Vec<String>,
}

fn compute_concentrations(planets: &[ExportedPlanet]) -> ConcentrationStats {
    let mut combust_planets = Vec::new();
    let mut sign_groups: HashMap<String, Vec<String>> = HashMap::new();
    let mut house_counts: HashMap<u8, usize> = HashMap::new();

    for p in planets {
        if p.is_combust {
            combust_planets.push(p.name.clone());
        }
        sign_groups.entry(p.sign.clone()).or_default().push(p.name.clone());
        *house_counts.entry(p.house).or_insert(0) += 1;
    }

    let mut stelliums = Vec::new();
    let mut dominant_sign = String::new();
    let mut dominant_sign_count = 0;
    let mut concentration_score = 0;

    for (sign, bodies) in sign_groups {
        let count = bodies.len();
        if count > dominant_sign_count {
            dominant_sign_count = count;
            dominant_sign = sign.clone();
        }
        if count >= 3 {
            concentration_score += if count >= 4 { 4 } else { 3 };
            stelliums.push(StelliumSignal { sign, count, bodies });
        }
    }

    let (dominant_house, dominant_house_count) = house_counts
        .into_iter()
        .max_by_key(|&(_, count)| count)
        .unwrap_or((0, 0));

    ConcentrationStats {
        dominant_sign,
        dominant_sign_count,
        dominant_house,
        dominant_house_count,
        concentration_score,
        stelliums,
        combust_planets,
    }
}

fn decompose_event_signals(event: &AstronomicalEvent, planets: &[ExportedPlanet]) -> EventSignals {
    let (aspect_score, conjunctions, oppositions) = scan_pairwise_aspects(planets);
    let conc = compute_concentrations(planets);

    let event_type_score = match event.category {
        EventCategory::SiderealSuryaSankranti if event.name.contains("Mesha") => 3,
        EventCategory::SiderealSuryaSankranti => 1,
        _ => 0,
    };
    let station_score = if event.category == EventCategory::PlanetaryStation { 2 } else { 0 };
    let is_eclipse = matches!(event.category, EventCategory::NewMoon | EventCategory::FullMoon)
        && event.note.as_deref().is_some_and(|n| n.contains("Eclipse"));
    let eclipse_score = if is_eclipse { 3 } else { 0 };
    let combust_score = conc.combust_planets.len() as u32;

    let total_priority_score = event_type_score
        + station_score
        + eclipse_score
        + aspect_score
        + conc.concentration_score
        + combust_score;
    let priority_tier = if total_priority_score >= 12 {
        "VERY HIGH"
    } else if total_priority_score >= 7 {
        "HIGH"
    } else {
        "MODERATE"
    };

    EventSignals {
        event_type_score,
        station_score,
        eclipse_score,
        aspect_score,
        concentration_score: conc.concentration_score,
        combust_score,
        total_priority_score,
        priority_tier: priority_tier.to_string(),
        dominant_sign: conc.dominant_sign,
        dominant_sign_count: conc.dominant_sign_count,
        dominant_house: conc.dominant_house,
        dominant_house_count: conc.dominant_house_count,
        stelliums: conc.stelliums,
        conjunctions,
        oppositions,
        combust_planets: conc.combust_planets,
    }
}

pub fn build_exported_event(
    event: &AstronomicalEvent,
    lat: f64,
    lon: f64,
    loc_name: &str,
) -> ExportedEvent {
    let utc = ResolvedUtcTime::from_jd(event.jd_ut1);
    let ephem = compute_ephemeris(
        fortune_core::CalendarDateTime::new(
            utc.year, utc.month, utc.day, utc.hour, utc.minute, utc.second,
        ),
        fortune_core::GeoCoordinate::new(lat, lon),
    )
    .expect("Ephemeris computation failed");

    let vedic = calculate_vedic(&ephem, lat);
    let (lagna_sign_idx, lagna_deg) =
        normalize_placement_display(vedic.lagna_sign, vedic.lagna_sidereal % 30.0);
    let planets = build_exported_planets(&vedic, lagna_sign_idx);
    let signals = decompose_event_signals(event, &planets);

    let chart = ExportedChart {
        location_name: loc_name.to_string(),
        latitude: lat,
        longitude: lon,
        ayanamsha_deg: ephem.true_ayanamsha_deg,
        lagna_sign: RASHI_NAMES[lagna_sign_idx as usize].to_string(),
        lagna_sign_index: lagna_sign_idx,
        lagna_degree: lagna_deg,
        planets,
    };

    ExportedEvent {
        id: utc.to_compact_id(event.category.id_prefix()),
        category: event.category.as_str().to_string(),
        relevance: event.relevance.as_str().to_string(),
        name: event.name.clone(),
        utc_moment: utc.to_utc_string(),
        local_moment: utc.to_kst_string(),
        julian_day_ut1: event.jd_ut1,
        solver_residual: event.residual.abs(),
        solver_iterations: event.iterations,
        note: event.note.clone(),
        chart,
        signals,
    }
}
