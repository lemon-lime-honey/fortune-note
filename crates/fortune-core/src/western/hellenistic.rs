//! Hellenistic Astrology calculation engine (Whole Sign House system).
//!
//! Based on Vettius Valens (Anthologies), Dorotheus of Sidon, and Paulus Alexandrinus.
//!
//! Excludes 17th-century Renaissance point scoring, Almuten calculations, and Detriment debility,
//! focusing on qualitative essential conditions (Domicile, Exaltation, Fall), Hermetic Lots,
//! sign-based geometry, and independent Midheaven (MC) action points.

use serde::{Deserialize, Serialize};

use crate::celestial::longitude_to_sign_and_degree;
use super::aspects::{self, TraditionalAspect};
use super::dignity::ClassicalPlanet;
use super::fixed_stars::FixedStarConjunction;
use super::parts::{self, ArabicPart};
use super::syzygy::PrenatalSyzygy;

/// Qualitative condition of a classical planet in Hellenistic astrology.
#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct HellenisticPlanetCondition {
    pub name: String,
    pub longitude: f64,
    pub sign_index: u8,
    pub sign_degree: f64,
    pub house_number: u8,
    pub is_in_domicile: bool,
    pub is_in_exaltation: bool,
    pub is_in_fall: bool,
    pub is_ruler_of_asc: bool,
    pub condition_label: String,
    #[serde(default)]
    pub bound_ruler: String,
    #[serde(default)]
    pub triplicity_day_ruler: String,
    #[serde(default)]
    pub triplicity_night_ruler: String,
    #[serde(default)]
    pub triplicity_participating_ruler: String,
    #[serde(default)]
    pub is_in_triplicity: bool,
}

/// Independent angle points in Hellenistic Whole Sign framework.
#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct HellenisticAnglePoints {
    pub ascendant: f64,
    pub ascendant_sign: u8,
    pub ascendant_degree: f64,
    pub midheaven: f64,
    pub midheaven_sign: u8,
    pub midheaven_degree: f64,
    pub midheaven_house: u8,
    pub is_mc_in_10th: bool,
}

/// Complete Hellenistic astrology dataset for Whole Sign charts.
#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct HellenisticData {
    pub planet_conditions: Vec<HellenisticPlanetCondition>,
    pub lots: Vec<ArabicPart>,
    pub angles: HellenisticAnglePoints,
    pub aspects: Vec<TraditionalAspect>,
    pub fixed_star_conjunctions: Vec<FixedStarConjunction>,
    pub prenatal_syzygy: Option<PrenatalSyzygy>,
}

/// Input parameters for Hellenistic Whole Sign calculation.
pub type HellenisticInput<'a> = super::WesternTraditionContext<'a>;

fn build_angle_points(ascendant: f64, midheaven: f64, cusps: &[f64; 12]) -> HellenisticAnglePoints {
    let (asc_sign, asc_deg) = longitude_to_sign_and_degree(ascendant);
    let (mc_sign, mc_deg) = longitude_to_sign_and_degree(midheaven);
    let mc_house = super::determine_house(midheaven, cusps);

    HellenisticAnglePoints {
        ascendant,
        ascendant_sign: asc_sign,
        ascendant_degree: asc_deg,
        midheaven,
        midheaven_sign: mc_sign,
        midheaven_degree: mc_deg,
        midheaven_house: mc_house,
        is_mc_in_10th: mc_house == 10,
    }
}

fn build_planet_conditions(
    planet_tuples: &[(&str, f64, f64)],
    cusps: &[f64; 12],
    asc_sign: u8,
) -> Vec<HellenisticPlanetCondition> {
    let mut conditions = Vec::with_capacity(7);
    for &(name, lon, _) in planet_tuples {
        let Some(cp) = ClassicalPlanet::from_name(name) else {
            continue;
        };
        let (sign_index, sign_degree) = longitude_to_sign_and_degree(lon);

        let is_in_domicile = cp.is_domicile_in(sign_index);
        let is_in_exaltation = cp.is_exalted_in(sign_index);
        let is_in_fall = cp.is_fall_in(sign_index);

        let condition_label = if is_in_domicile {
            "Domicile"
        } else if is_in_exaltation {
            "Exaltation"
        } else if is_in_fall {
            "Fall"
        } else {
            "Peregrine"
        }
        .to_string();

        let bound_ruler = super::dignity::egyptian_term(sign_index, sign_degree).name().to_string();
        let (t_day, t_night, t_part) = super::dignity::dorothean_triplicity_rulers(sign_index);

        conditions.push(HellenisticPlanetCondition {
            name: name.to_string(),
            longitude: lon,
            sign_index,
            sign_degree,
            house_number: super::determine_house(lon, cusps),
            is_in_domicile,
            is_in_exaltation,
            is_in_fall,
            is_ruler_of_asc: cp.is_domicile_in(asc_sign),
            condition_label,
            bound_ruler,
            triplicity_day_ruler: t_day.name().to_string(),
            triplicity_night_ruler: t_night.name().to_string(),
            triplicity_participating_ruler: t_part.name().to_string(),
            is_in_triplicity: cp == t_day || cp == t_night || cp == t_part,
        });
    }
    conditions
}

/// Calculate Hellenistic chart dataset for a Whole Sign chart.
pub fn calculate_hellenistic_data(input: &HellenisticInput<'_>) -> HellenisticData {
    let angles = build_angle_points(input.ascendant, input.midheaven, input.cusps);
    let planet_conditions = build_planet_conditions(input.planet_tuples, input.cusps, angles.ascendant_sign);
    let lots = parts::calculate_hellenistic_lots_from_context(&input.lot_calc_context());
    let aspects = aspects::calculate_traditional_aspects(input.planet_tuples);
    let (_, fixed_star_conjunctions) = input.fixed_star_bundle();
    let prenatal_syzygy = input.prenatal_syzygy();

    HellenisticData {
        planet_conditions,
        lots,
        angles,
        aspects,
        fixed_star_conjunctions,
        prenatal_syzygy,
    }
}
