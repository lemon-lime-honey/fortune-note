//! William Lilly's 5-Fold Essential Dignities and Accidental Dignity Scoring (CA p. 101-115).

mod tables;

use serde::{Deserialize, Serialize};
use crate::celestial::longitude_to_sign_and_degree;
use super::fixed_stars::FixedStarConjunction;

pub use tables::{
    chaldean_face, domicile_ruler, dorothean_triplicity_rulers, egyptian_term,
    evaluate_essential_dignities, exaltation_ruler, ptolemaic_term, triplicity_rulers,
    ClassicalPlanet, EssentialDignities, DOMICILE_RULERS, EXALTATIONS,
};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct PlanetDignityReport {
    pub planet: ClassicalPlanet,
    pub longitude: f64,
    pub sign_index: u8,
    pub sign_degree: f64,
    pub house_number: u8,
    pub is_in_domicile: bool,
    pub is_in_exaltation: bool,
    pub is_in_triplicity: bool,
    pub is_in_term: bool,
    pub is_in_face: bool,
    pub is_in_detriment: bool,
    pub is_in_fall: bool,
    pub is_peregrine: bool,
    pub essential_score: i32,
    pub accidental_score: i32,
    pub total_lilly_score: i32,
    pub accidental_factors: Vec<String>,
}

impl PlanetDignityReport {
    /// Format active dignity/debility flags in canonical William Lilly order.
    /// When `score_sep` is `Some(sep)`, appends signed Lilly point weights (e.g. `"Domicile (+5)"` or `"Domicile(+5)"`).
    pub fn format_status_tags(&self, score_sep: Option<&str>, empty_label: &str) -> String {
        let flags = [
            (self.is_in_domicile, "Domicile", "+5"),
            (self.is_in_exaltation, "Exaltation", "+4"),
            (self.is_in_triplicity, "Triplicity", "+3"),
            (self.is_in_term, "Term", "+2"),
            (self.is_in_face, "Face", "+1"),
            (self.is_in_detriment, "Detriment", "-5"),
            (self.is_in_fall, "Fall", "-4"),
            (self.is_peregrine, "Peregrine", "-5"),
        ];
        let tags: Vec<String> = flags
            .into_iter()
            .filter_map(|(active, name, pts)| {
                if !active {
                    None
                } else if let Some(sep) = score_sep {
                    Some(format!("{name}{sep}({pts})"))
                } else {
                    Some(name.to_string())
                }
            })
            .collect();
        if tags.is_empty() {
            empty_label.to_string()
        } else {
            tags.join(", ")
        }
    }
}

/// Bundled context for William Lilly essential and accidental dignity evaluation.
pub struct PlanetDignityInput<'a> {
    pub planet: ClassicalPlanet,
    pub longitude: f64,
    pub speed: f64,
    pub house_number: u8,
    pub sun_longitude: f64,
    pub is_day_chart: bool,
    pub north_node_lon: f64,
    pub south_node_lon: f64,
    pub other_planets: &'a [(&'a str, f64)],
    pub fixed_star_conjunctions: &'a [FixedStarConjunction],
}

struct ScoreAcc {
    score: i32,
    factors: Vec<String>,
}

impl ScoreAcc {
    fn new() -> Self {
        Self { score: 0, factors: Vec::new() }
    }

    fn add(&mut self, pts: i32, label: impl Into<String>) {
        self.score += pts;
        self.factors.push(label.into());
    }
}

fn score_house_and_joy(planet: ClassicalPlanet, house: u8, acc: &mut ScoreAcc) {
    let house_entry: Option<(i32, &str)> = match house {
        1 | 10 => Some((5, "In 1st/10th House (+5)")),
        4 | 7 => Some((4, "In 4th/7th House (+4)")),
        11 => Some((4, "In 11th House (+4)")),
        5 => Some((3, "In 5th House (+3)")),
        2 => Some((3, "In 2nd House (+3)")),
        9 => Some((2, "In 9th House (+2)")),
        3 => Some((1, "In 3rd House (+1)")),
        8 => Some((-2, "In 8th House (-2)")),
        6 | 12 => Some((-5, "In 6th/12th House (-5)")),
        _ => None,
    };
    if let Some((pts, label)) = house_entry {
        acc.add(pts, label);
    }

    let is_joy = matches!(
        (planet, house),
        (ClassicalPlanet::Mercury, 1) | (ClassicalPlanet::Moon, 3) | (ClassicalPlanet::Venus, 5)
            | (ClassicalPlanet::Mars, 6) | (ClassicalPlanet::Sun, 9)
            | (ClassicalPlanet::Jupiter, 11) | (ClassicalPlanet::Saturn, 12)
    );
    if is_joy {
        acc.add(2, "Joy in House (+2)");
    }
}

fn score_motion_and_speed(planet: ClassicalPlanet, speed: f64, acc: &mut ScoreAcc) {
    if !matches!(planet, ClassicalPlanet::Sun | ClassicalPlanet::Moon) {
        if speed < 0.0 {
            acc.add(-5, "Retrograde (-5)");
        } else {
            acc.add(4, "Direct in Motion (+4)");
        }
    }
    // Classical Lilly CA p. 115: Swift in motion requires forward (direct) speed exceeding mean motion.
    if speed > planet.average_daily_motion() {
        acc.add(2, "Swift in Motion (+2)");
    } else {
        acc.add(-2, "Slow in Motion (-2)");
    }
}

fn score_solar_phase_and_beams(
    planet: ClassicalPlanet,
    norm_lon: f64,
    sign_index: u8,
    sun_longitude: f64,
    acc: &mut ScoreAcc,
) {
    if planet == ClassicalPlanet::Sun {
        return;
    }
    let norm_sun = sun_longitude.rem_euclid(360.0);
    let elong = (norm_lon - norm_sun).rem_euclid(360.0);
    match planet {
        ClassicalPlanet::Mars | ClassicalPlanet::Jupiter | ClassicalPlanet::Saturn => {
            if elong > 180.0 { acc.add(2, "Oriental of the Sun (+2)"); }
            else if elong > 1e-6 { acc.add(-2, "Occidental of the Sun (-2)"); }
        }
        ClassicalPlanet::Mercury | ClassicalPlanet::Venus => {
            if elong > 1e-6 && elong < 180.0 { acc.add(2, "Occidental of the Sun (+2)"); }
            else if elong > 180.0 { acc.add(-2, "Oriental of the Sun (-2)"); }
        }
        ClassicalPlanet::Moon => {
            if elong < 180.0 { acc.add(2, "Increasing in Light (+2)"); }
            else { acc.add(-2, "Decreasing in Light (-2)"); }
        }
        ClassicalPlanet::Sun => {}
    }

    let diff = (norm_lon - norm_sun).abs();
    let sep = if diff > 180.0 { 360.0 - diff } else { diff };
    let same_sign = sign_index == (norm_sun / 30.0).floor() as u8 % 12;
    if sep <= 17.0 / 60.0 && same_sign {
        acc.add(5, "Cazimi / Heart of the Sun (+5)");
    } else if sep <= 8.5 && same_sign {
        acc.add(-6, "Combust in Same Sign (-6)");
    } else if sep <= 17.0 {
        acc.add(-4, "Under the Sunbeams (-4)");
    } else {
        acc.add(5, "Free from Sun's Beams (+5)");
    }
}

fn score_nodes_and_fixed_stars(input: &PlanetDignityInput<'_>, norm_lon: f64, acc: &mut ScoreAcc) {
    let sep_to = |target: f64| {
        let d = (norm_lon - target.rem_euclid(360.0)).abs();
        if d > 180.0 { 360.0 - d } else { d }
    };
    if sep_to(input.north_node_lon) <= 1.5 {
        acc.add(4, "Conjunct North Node (+4)");
    }
    if sep_to(input.south_node_lon) <= 1.5 {
        acc.add(-4, "Conjunct South Node (-4)");
    }

    // Only astrologically qualified (visible & within latitude/magnitude rules) fixed stars modify Lilly score.
    for sc in input.fixed_star_conjunctions {
        if !sc.is_qualified || sc.body_name != input.planet.name() || sc.orb > 1.0 {
            continue;
        }
        if sc.star_name.starts_with("Regulus") {
            acc.add(6, "Conjunct Regulus (+6)");
        } else if sc.star_name.starts_with("Spica") {
            acc.add(5, "Conjunct Spica (+5)");
        } else if sc.star_name.starts_with("Algol") {
            acc.add(-5, "Conjunct Caput Algol (-5)");
        }
    }
}

fn partile_aspect_points(other_cp: ClassicalPlanet, sign_diff: u8) -> Option<(i32, &'static str)> {
    match (other_cp, sign_diff) {
        (ClassicalPlanet::Jupiter | ClassicalPlanet::Venus, 0) => Some((5, "Partile Conjunction")),
        (ClassicalPlanet::Jupiter | ClassicalPlanet::Venus, 4 | 8) => Some((4, "Partile Trine")),
        (ClassicalPlanet::Jupiter | ClassicalPlanet::Venus, 2 | 10) => Some((3, "Partile Sextile")),
        (ClassicalPlanet::Mars | ClassicalPlanet::Saturn, 0) => Some((-5, "Partile Conjunction")),
        (ClassicalPlanet::Mars | ClassicalPlanet::Saturn, 6) => Some((-4, "Partile Opposition")),
        (ClassicalPlanet::Mars | ClassicalPlanet::Saturn, 3 | 9) => Some((-3, "Partile Square")),
        _ => None,
    }
}

fn score_partile_aspects(
    planet: ClassicalPlanet,
    sign_index: u8,
    sign_degree: f64,
    other_planets: &[(&str, f64)],
    acc: &mut ScoreAcc,
) {
    let deg_int = sign_degree.floor() as i32;
    for &(other_name, raw_lon) in other_planets {
        let Some(other_cp) = ClassicalPlanet::from_name(other_name) else { continue };
        if other_cp == planet {
            continue;
        }
        let norm_other = raw_lon.rem_euclid(360.0);
        let other_sign = (norm_other / 30.0).floor() as u8 % 12;
        let other_deg = norm_other - (other_sign as f64 * 30.0);
        if deg_int != other_deg.floor() as i32 {
            continue;
        }
        let sign_diff = (sign_index as i16 - other_sign as i16).rem_euclid(12) as u8;
        if let Some((pts, label)) = partile_aspect_points(other_cp, sign_diff) {
            acc.add(pts, format!("{} with {} ({:+})", label, other_cp.name(), pts));
        }
    }
}

/// Evaluate bodily besiegement of `planet` (`norm_lon`) between Mars (`m_lon`) and Saturn (`s_lon`)
/// using William Lilly's combined moiety orbs (`Mars.moiety + planet.moiety`, `Saturn.moiety + planet.moiety`).
/// Returns `Some((dist_to_mars, dist_to_saturn))` when `planet` lies strictly inside the short arc
/// between Mars and Saturn and within combined moiety distance of both infortunes.
pub fn evaluate_bodily_besiegement(
    planet: ClassicalPlanet,
    planet_lon: f64,
    mars_lon: f64,
    saturn_lon: f64,
) -> Option<(f64, f64)> {
    if matches!(planet, ClassicalPlanet::Mars | ClassicalPlanet::Saturn) {
        return None;
    }
    let angular_dist = |a: f64, b: f64| {
        let d = (a - b).abs().rem_euclid(360.0);
        if d > 180.0 { 360.0 - d } else { d }
    };
    let max_span = (ClassicalPlanet::Mars.moiety() + ClassicalPlanet::Saturn.moiety()) * 2.0;
    if angular_dist(mars_lon, saturn_lon) > max_span {
        return None;
    }
    let arc_ms = (saturn_lon - mars_lon).rem_euclid(360.0);
    let is_between = if arc_ms <= 180.0 {
        let d = (planet_lon - mars_lon).rem_euclid(360.0);
        d > 0.001 && d < arc_ms - 0.001
    } else {
        let rev_arc = (mars_lon - saturn_lon).rem_euclid(360.0);
        let d = (planet_lon - saturn_lon).rem_euclid(360.0);
        d > 0.001 && d < rev_arc - 0.001
    };
    if !is_between {
        return None;
    }
    let dist_m = angular_dist(planet_lon, mars_lon);
    let dist_s = angular_dist(planet_lon, saturn_lon);
    let p_moiety = planet.moiety();
    if dist_m <= ClassicalPlanet::Mars.moiety() + p_moiety
        && dist_s <= ClassicalPlanet::Saturn.moiety() + p_moiety
    {
        Some((dist_m, dist_s))
    } else {
        None
    }
}

fn score_besiegement(
    planet: ClassicalPlanet,
    norm_lon: f64,
    other_planets: &[(&str, f64)],
    acc: &mut ScoreAcc,
) {
    let find_body = |target: ClassicalPlanet| {
        other_planets
            .iter()
            .find(|&&(n, _)| ClassicalPlanet::from_name(n) == Some(target))
            .map(|&(_, lon)| lon.rem_euclid(360.0))
    };
    let (Some(m_lon), Some(s_lon)) = (find_body(ClassicalPlanet::Mars), find_body(ClassicalPlanet::Saturn)) else {
        return;
    };
    if evaluate_bodily_besiegement(planet, norm_lon, m_lon, s_lon).is_some() {
        acc.add(-5, "Besieged by Mars and Saturn (-5)");
    }
}

/// Calculate complete William Lilly essential and accidental dignity scores (CA p. 115).
pub fn calculate_planet_dignity_with_context(input: &PlanetDignityInput<'_>) -> PlanetDignityReport {
    let norm_lon = input.longitude.rem_euclid(360.0);
    let (sign_index, sign_degree) = longitude_to_sign_and_degree(norm_lon);
    let d = evaluate_essential_dignities(norm_lon, input.is_day_chart);

    let is_in_domicile = d.domicile == input.planet;
    let is_in_exaltation = d.exaltation == Some(input.planet);
    let is_in_triplicity = d.triplicity == input.planet;
    let is_in_term = d.term == input.planet;
    let is_in_face = d.face == input.planet;
    let is_in_detriment = input.planet.is_detriment_in(sign_index);
    let is_in_fall = input.planet.is_fall_in(sign_index);
    let (positive_score, highest_dignity) = d.positive_score_and_highest(input.planet);
    let is_peregrine = highest_dignity == 0;

    let essential_score = positive_score
        + if is_in_detriment { -5 } else { 0 }
        + if is_in_fall { -4 } else { 0 }
        + if is_peregrine { -5 } else { 0 };

    let mut acc = ScoreAcc::new();
    score_house_and_joy(input.planet, input.house_number, &mut acc);
    score_motion_and_speed(input.planet, input.speed, &mut acc);
    score_solar_phase_and_beams(input.planet, norm_lon, sign_index, input.sun_longitude, &mut acc);
    score_nodes_and_fixed_stars(input, norm_lon, &mut acc);
    score_partile_aspects(input.planet, sign_index, sign_degree, input.other_planets, &mut acc);
    score_besiegement(input.planet, norm_lon, input.other_planets, &mut acc);

    PlanetDignityReport {
        planet: input.planet,
        longitude: input.longitude,
        sign_index,
        sign_degree,
        house_number: input.house_number,
        is_in_domicile,
        is_in_exaltation,
        is_in_triplicity,
        is_in_term,
        is_in_face,
        is_in_detriment,
        is_in_fall,
        is_peregrine,
        essential_score,
        accidental_score: acc.score,
        total_lilly_score: essential_score + acc.score,
        accidental_factors: acc.factors,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn sample_input(planet: ClassicalPlanet, longitude: f64, speed: f64, sun_longitude: f64) -> PlanetDignityInput<'static> {
        PlanetDignityInput {
            planet, longitude, speed, house_number: 1, sun_longitude,
            is_day_chart: true, north_node_lon: 120.0, south_node_lon: 300.0,
            other_planets: &[], fixed_star_conjunctions: &[],
        }
    }

    #[test]
    fn test_egyptian_vs_ptolemaic_terms() {
        assert_eq!(egyptian_term(0, 13.0), ClassicalPlanet::Mercury);
        assert_eq!(ptolemaic_term(0, 13.0), ClassicalPlanet::Venus);
        assert_eq!(egyptian_term(1, 27.5), ClassicalPlanet::Saturn);
        assert_eq!(ptolemaic_term(1, 27.5), ClassicalPlanet::Mars);
        assert_eq!(egyptian_term(6, 12.0), ClassicalPlanet::Mercury);
        assert_eq!(ptolemaic_term(6, 12.0), ClassicalPlanet::Jupiter);
    }

    #[test]
    fn test_peregrine_and_combust_rules() {
        let mut inp = sample_input(ClassicalPlanet::Mars, 32.0, 0.5, 90.0);
        inp.house_number = 7;
        let report = calculate_planet_dignity_with_context(&inp);
        assert!(report.is_in_detriment && report.is_peregrine);
        assert_eq!(report.essential_score, -10);

        let same_sign = calculate_planet_dignity_with_context(&sample_input(ClassicalPlanet::Mercury, 25.0, 1.2, 29.0));
        assert!(same_sign.accidental_factors.iter().any(|f| f.contains("Combust in Same Sign (-6)")));

        let diff_sign = calculate_planet_dignity_with_context(&sample_input(ClassicalPlanet::Mercury, 32.0, 1.2, 29.0));
        assert!(diff_sign.accidental_factors.iter().any(|f| f.contains("Under the Sunbeams (-4)")));
        assert!(!diff_sign.accidental_factors.iter().any(|f| f.contains("Combust")));
    }

    #[test]
    fn test_retrograde_is_not_swift_and_unqualified_star_ignored() {
        let retro = calculate_planet_dignity_with_context(&sample_input(ClassicalPlanet::Mercury, 100.0, -1.3, 200.0));
        assert!(retro.accidental_factors.iter().any(|f| f.contains("Retrograde (-5)")));
        assert!(retro.accidental_factors.iter().any(|f| f.contains("Slow in Motion (-2)")));
        assert!(!retro.accidental_factors.iter().any(|f| f.contains("Swift in Motion")));

        let unqual_algol = [FixedStarConjunction {
            star_name: "Algol".into(), korean_name: "알골".into(), body_name: "Mars".into(),
            star_longitude: 56.0, star_latitude: 22.4, star_magnitude: 2.12, body_longitude: 56.2,
            orb: 0.2, is_visible: false, max_altitude: -5.0, is_qualified: false,
            qualification_status: super::super::fixed_stars::StarQualificationStatus::BelowHorizon,
            qualification_reason: "Below horizon (never rises at latitude)".into(),
            nature: "Saturn / Mars".into(), meaning: "Danger".into(),
        }];
        let mut inp = sample_input(ClassicalPlanet::Mars, 56.2, 0.7, 200.0);
        inp.fixed_star_conjunctions = &unqual_algol;
        let rep = calculate_planet_dignity_with_context(&inp);
        assert!(!rep.accidental_factors.iter().any(|f| f.contains("Algol")));
    }

    #[test]
    fn test_partile_aspect_requires_same_integer_degree() {
        let cross_degree = [("Jupiter", 120.0 + 16.2)];
        let mut platic_inp = sample_input(ClassicalPlanet::Mars, 15.8, 0.5, 200.0);
        platic_inp.other_planets = &cross_degree;
        let platic_rep = calculate_planet_dignity_with_context(&platic_inp);
        assert!(
            !platic_rep.accidental_factors.iter().any(|f| f.contains("Partile Trine with Jupiter")),
            "15.8° vs 16.2° crosses integer degree boundary and must not count as Partile"
        );

        let same_degree = [("Jupiter", 120.0 + 15.1)];
        let mut partile_inp = sample_input(ClassicalPlanet::Mars, 15.8, 0.5, 200.0);
        partile_inp.other_planets = &same_degree;
        let partile_rep = calculate_planet_dignity_with_context(&partile_inp);
        assert!(
            partile_rep.accidental_factors.iter().any(|f| f.contains("Partile Trine with Jupiter (+4)")),
            "15.8° vs 15.1° shares integer degree 15° and must count as Partile"
        );
    }
}
