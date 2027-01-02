//! Mutual Reception and Horary Perfection Mechanisms.
//!
//! Based on Christian Astrology (1647), Chapter XIX (p. 110-112) & Chapter XXIII.
//!
//! Implements:
//! - Mutual Reception (Domicile, Exaltation, Mixed Major/Minor, Minor by Triplicity/Term/Face)
//! - Translation of Light (Lilly CA p. 110)
//! - Collection of Light (Lilly CA p. 110)
//! - Besiegement between the infortunes Mars and Saturn (Lilly CA p. 113)

use serde::{Deserialize, Serialize};
use super::aspects::{calculate_traditional_aspects, evaluate_aspect_kinematics, TraditionalAspect};
use super::dignity::{
    evaluate_bodily_besiegement, evaluate_essential_dignities, ClassicalPlanet,
};

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct MutualReception {
    pub planet1: String,
    pub planet2: String,
    pub reception_type: String, // "Domicile", "Exaltation", "Mixed (Domicile & Exaltation)", "Mixed (Major & Minor)", "Minor"
    pub description: String,
}

#[derive(Clone, Copy, PartialEq, Eq)]
enum ReceptionSideStrength {
    None,
    SingleMinor,
    CompoundMinor,
    Exaltation,
    Domicile,
}

fn side_reception_strength(dignities: &[&str]) -> ReceptionSideStrength {
    if dignities.contains(&"Domicile") {
        ReceptionSideStrength::Domicile
    } else if dignities.contains(&"Exaltation") {
        ReceptionSideStrength::Exaltation
    } else {
        match dignities.len() {
            0 => ReceptionSideStrength::None,
            1 => ReceptionSideStrength::SingleMinor,
            _ => ReceptionSideStrength::CompoundMinor,
        }
    }
}

/// Classify mutual reception level under Lilly's major/minor dignity rules (CA p. 111-112).
fn classify_mutual_reception_type(
    s1: ReceptionSideStrength,
    s2: ReceptionSideStrength,
) -> Option<&'static str> {
    use ReceptionSideStrength::*;
    match (s1, s2) {
        (None, _) | (_, None) => Option::None,
        (SingleMinor, SingleMinor | CompoundMinor) | (CompoundMinor, SingleMinor) => Option::None,
        (Domicile, Domicile) => Some("Domicile"),
        (Exaltation, Exaltation) => Some("Exaltation"),
        (Domicile, Exaltation) | (Exaltation, Domicile) => Some("Mixed (Domicile & Exaltation)"),
        (Domicile | Exaltation, _) | (_, Domicile | Exaltation) => Some("Mixed (Major & Minor)"),
        (CompoundMinor, CompoundMinor) => Some("Minor"),
    }
}

fn evaluate_pair_mutual_reception(
    first: (&str, f64),
    second: (&str, f64),
    is_day_chart: bool,
) -> Option<MutualReception> {
    let (name1, lon1) = first;
    let (name2, lon2) = second;
    let p1 = ClassicalPlanet::from_name(name1)?;
    let p2 = ClassicalPlanet::from_name(name2)?;

    let p1_in_p2 = evaluate_essential_dignities(lon1, is_day_chart).dignities_of(p2);
    let p2_in_p1 = evaluate_essential_dignities(lon2, is_day_chart).dignities_of(p1);
    let reception_type = classify_mutual_reception_type(
        side_reception_strength(&p1_in_p2),
        side_reception_strength(&p2_in_p1),
    )?;

    Some(MutualReception {
        planet1: name1.to_string(),
        planet2: name2.to_string(),
        reception_type: reception_type.to_string(),
        description: format!(
            "{} in {} of {}, and {} in {} of {}",
            name1,
            p1_in_p2.join("/"),
            name2,
            name2,
            p2_in_p1.join("/"),
            name1
        ),
    })
}

/// Detect mutual receptions between all pairs of classical planets.
pub fn find_mutual_receptions(
    planets: &[(&str, f64)],
    is_day_chart: bool,
) -> Vec<MutualReception> {
    let mut results = Vec::new();
    for i in 0..planets.len() {
        for &second in &planets[(i + 1)..] {
            if let Some(rec) = evaluate_pair_mutual_reception(planets[i], second, is_day_chart) {
                results.push(rec);
            }
        }
    }
    results
}

/// Perfection and Impediment report.
#[derive(Debug, Clone, Default, Serialize, Deserialize)]
pub struct PerfectionReport {
    pub translation_of_light: Vec<String>,
    pub collection_of_light: Vec<String>,
    pub besiegement: Vec<String>,
}

fn is_same_pair(a: &TraditionalAspect, p1: &str, p2: &str) -> bool {
    (a.planet1 == p1 && a.planet2 == p2) || (a.planet1 == p2 && a.planet2 == p1)
}

fn has_direct_applying_aspect(aspects: &[TraditionalAspect], p1_name: &str, p2_name: &str) -> bool {
    aspects.iter().any(|a| is_same_pair(a, p1_name, p2_name) && a.is_applying)
}

#[derive(Clone, Copy)]
struct PlanetMotion<'a> {
    name: &'a str,
    lon: f64,
    speed: f64,
}

impl<'a> PlanetMotion<'a> {
    fn from_tuple(raw: (&'a str, f64, f64)) -> Self {
        Self { name: raw.0, lon: raw.1, speed: raw.2 }
    }
}

#[derive(Default)]
struct TranslatorWindow<'a> {
    last_sep: Option<(&'a str, &'a str, f64)>,
    next_app: Option<(&'a str, &'a str, f64)>,
}

impl<'a> TranslatorWindow<'a> {
    fn record_pair(
        &mut self,
        translator: PlanetMotion<'a>,
        target: PlanetMotion<'a>,
        aspects: &'a [TraditionalAspect],
    ) {
        for a in aspects.iter().filter(|a| is_same_pair(a, translator.name, target.name)) {
            let kin = evaluate_aspect_kinematics(
                translator.lon,
                translator.speed,
                target.lon,
                target.speed,
                a.exact_angle,
            );
            if !a.is_applying && kin.elapsed_since_separation.is_finite() {
                if self.last_sep.is_none_or(|(_, _, best)| kin.elapsed_since_separation < best) {
                    self.last_sep =
                        Some((target.name, a.aspect_type.as_str(), kin.elapsed_since_separation));
                }
            } else if a.is_applying
                && a.will_perfect_in_sign
                && kin.time_to_perfection.is_finite()
                && self.next_app.is_none_or(|(_, _, best)| kin.time_to_perfection < best)
            {
                self.next_app = Some((target.name, a.aspect_type.as_str(), kin.time_to_perfection));
            }
        }
    }
}

fn evaluate_planet_translation(
    t_idx: usize,
    planets: &[(&str, f64, f64)],
    aspects: &[TraditionalAspect],
) -> Option<String> {
    let translator = PlanetMotion::from_tuple(planets[t_idx]);
    let t_cp = ClassicalPlanet::from_name(translator.name)?;
    let mut window = TranslatorWindow::default();

    for (j, &raw_target) in planets.iter().enumerate() {
        if t_idx == j {
            continue;
        }
        let target = PlanetMotion::from_tuple(raw_target);
        let Some(p_cp) = ClassicalPlanet::from_name(target.name) else { continue };
        if t_cp.chaldean_speed_rank() <= p_cp.chaldean_speed_rank()
            || translator.speed.abs() > target.speed.abs()
        {
            window.record_pair(translator, target, aspects);
        }
    }

    let ((p1_name, sep_asp, _), (p2_name, app_asp, _)) = (window.last_sep?, window.next_app?);
    if p1_name == p2_name || has_direct_applying_aspect(aspects, p1_name, p2_name) {
        return None;
    }
    Some(format!(
        "{} (speed {:+.2}°/d) translates light from {p1_name} (separating {sep_asp}) to {p2_name} (applying {app_asp})",
        translator.name, translator.speed
    ))
}

/// Translation of Light (Lilly CA p. 110):
/// Lighter/faster planet T separates from P1 and immediately applies to P2 in sign.
fn find_translations_of_light(
    planets: &[(&str, f64, f64)],
    aspects: &[TraditionalAspect],
) -> Vec<String> {
    let mut translation = Vec::new();
    for idx in 0..planets.len() {
        if let Some(desc) = evaluate_planet_translation(idx, planets, aspects)
            && !translation.contains(&desc)
        {
            translation.push(desc);
        }
    }
    translation
}

fn find_lighter_applicants_to_collector<'a>(
    c_idx: usize,
    planets: &[(&'a str, f64, f64)],
    aspects: &'a [TraditionalAspect],
) -> Vec<(&'a str, &'a str)> {
    let (c_name, _, c_speed) = planets[c_idx];
    let Some(c_cp) = ClassicalPlanet::from_name(c_name) else {
        return Vec::new();
    };
    let mut applicants = Vec::new();
    for (j, &(p_name, _, p_speed)) in planets.iter().enumerate() {
        if j == c_idx {
            continue;
        }
        let Some(p_cp) = ClassicalPlanet::from_name(p_name) else { continue };
        let is_lighter_or_faster =
            p_cp.chaldean_speed_rank() < c_cp.chaldean_speed_rank() || p_speed.abs() > c_speed.abs();
        if !is_lighter_or_faster {
            continue;
        }
        if let Some(asp) = aspects
            .iter()
            .find(|a| is_same_pair(a, p_name, c_name) && a.is_applying && a.will_perfect_in_sign)
        {
            applicants.push((p_name, asp.aspect_type.as_str()));
        }
    }
    applicants
}

/// Collection of Light (Lilly CA p. 110):
/// Heavier slower planet C collects light from both P1 and P2 applying in sign.
fn find_collections_of_light(
    planets: &[(&str, f64, f64)],
    aspects: &[TraditionalAspect],
) -> Vec<String> {
    let mut collection = Vec::new();
    for (c_idx, &(c_name, _, c_speed)) in planets.iter().enumerate() {
        let applicants = find_lighter_applicants_to_collector(c_idx, planets, aspects);
        for u in 0..applicants.len() {
            let (p1_name, asp1) = applicants[u];
            for &(p2_name, asp2) in &applicants[(u + 1)..] {
                if !has_direct_applying_aspect(aspects, p1_name, p2_name) {
                    let desc = format!(
                        "{c_name} (speed {c_speed:+.2}°/d) collects light from {p1_name} (applying {asp1}) and {p2_name} (applying {asp2})"
                    );
                    if !collection.contains(&desc) {
                        collection.push(desc);
                    }
                }
            }
        }
    }
    collection
}

/// Bodily Besiegement (Lilly CA p. 113) — shared moiety-based evaluator in `dignity`.
fn find_bodily_besiegements(planets: &[(&str, f64, f64)]) -> Vec<String> {
    let mut besiegement = Vec::new();
    let mars = planets.iter().find(|(n, _, _)| *n == "Mars");
    let saturn = planets.iter().find(|(n, _, _)| *n == "Saturn");
    if let (Some(&(_, m_lon, _)), Some(&(_, s_lon, _))) = (mars, saturn) {
        for &(p_name, p_lon, _) in planets {
            let Some(cp) = ClassicalPlanet::from_name(p_name) else { continue };
            if let Some((dist_m, dist_s)) = evaluate_bodily_besiegement(cp, p_lon, m_lon, s_lon) {
                besiegement.push(format!(
                    "{} is besieged between Mars ({:.1}°) and Saturn ({:.1}°) [Dist to Mars: {:.1}°, Dist to Saturn: {:.1}°]",
                    p_name, m_lon, s_lon, dist_m, dist_s
                ));
            }
        }
    }
    besiegement
}

/// Analyze traditional perfection mechanisms (Translation, Collection, Besiegement).
pub fn analyze_perfection_mechanisms(
    planets: &[(&str, f64, f64)], // (name, longitude, speed)
) -> PerfectionReport {
    let aspects = calculate_traditional_aspects(planets);
    PerfectionReport {
        translation_of_light: find_translations_of_light(planets, &aspects),
        collection_of_light: find_collections_of_light(planets, &aspects),
        besiegement: find_bodily_besiegements(planets),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_mutual_receptions_domicile_and_mixed() {
        // Mars in Capricorn (Saturn domicile), Saturn in Scorpio (Mars domicile) -> Domicile
        let planets = [
            ("Mars", 275.0),   // Capricorn 5° (Saturn domicile, Mars exaltation)
            ("Saturn", 220.0), // Scorpio 10° (Mars domicile)
        ];
        let receptions = find_mutual_receptions(&planets, true);
        assert_eq!(receptions.len(), 1);
        assert_eq!(receptions[0].reception_type, "Domicile");

        // Sun in Scorpio (Mars domicile), Mars in Sagittarius (Sun triplicity in day)
        // -> Mixed (Major & Minor)
        let planets2 = [
            ("Sun", 220.0),    // Scorpio 10° (Mars domicile)
            ("Mars", 250.0),   // Sagittarius 10° (Sun day triplicity)
        ];
        let receptions2 = find_mutual_receptions(&planets2, true);
        assert_eq!(receptions2.len(), 1);
        assert_eq!(receptions2[0].reception_type, "Mixed (Major & Minor)");
    }

    #[test]
    fn test_translation_of_light() {
        // Moon (fast: 13°/d at 15° Leo)
        // Mars (slow: 0.6°/d at 10° Leo) -> Moon is separating from Mars (Conjunction, 5° past)
        // Venus (medium: 1.1°/d at 20° Leo) -> Moon is applying to Venus (Conjunction, 5° ahead)
        // Mars and Venus are 10° apart (outside direct conjunction orb of 7.5°)
        let planets = [
            ("Mars", 130.0, 0.6),   // 10° Leo
            ("Moon", 135.0, 13.0),  // 15° Leo (translates light)
            ("Venus", 140.0, 1.1),  // 20° Leo
        ];

        let report = analyze_perfection_mechanisms(&planets);
        assert!(!report.translation_of_light.is_empty(), "Translation of light must be detected");
        assert!(report.translation_of_light[0].contains("Moon"));
        assert!(report.translation_of_light[0].contains("translates light from Mars"));
        assert!(report.translation_of_light[0].contains("to Venus"));
    }

    #[test]
    fn test_collection_of_light() {
        // Saturn (slowest: 0.05°/d at 100° Cancer)
        // Mercury (fast: 1.5°/d at 95° Cancer) applying to Saturn
        // Venus (fast: 1.2°/d at 93° Cancer) applying to Saturn
        // Mercury and Venus are 2° apart but both applying to Saturn
        let planets = [
            ("Mercury", 95.0, 1.5),
            ("Venus", 93.0, 1.2),
            ("Saturn", 100.0, 0.05),
        ];

        let report = analyze_perfection_mechanisms(&planets);
        assert!(!report.collection_of_light.is_empty(), "Collection of light must be detected");
        assert!(report.collection_of_light[0].contains("Saturn"));
        assert!(report.collection_of_light[0].contains("collects light"));
    }

    #[test]
    fn test_bodily_besiegement() {
        // Mars at 100°, Saturn at 112° (distance 12°)
        // Venus at 106° (right in the middle of Mars and Saturn)
        let planets = [
            ("Mars", 100.0, 0.6),
            ("Venus", 106.0, 1.2),
            ("Saturn", 112.0, 0.05),
        ];

        let report = analyze_perfection_mechanisms(&planets);
        assert_eq!(report.besiegement.len(), 1, "Venus should be besieged between Mars and Saturn");
        assert!(report.besiegement[0].contains("Venus is besieged between Mars"));
    }
}
