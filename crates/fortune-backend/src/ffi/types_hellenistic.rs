//! Typed UniFFI Records for Vettius Valens Hellenistic datasets.

use fortune_core::western::{
    HellenisticAnglePoints, HellenisticData, HellenisticPlanetCondition,
};

use super::types_traditional::{
    FfiArabicPart, FfiFixedStarConjunction, FfiPrenatalSyzygy, FfiTraditionalAspect,
};

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiHellenisticPlanetCondition {
    pub name: String,
    pub longitude: f64,
    pub sign_index: i32,
    pub sign_degree: f64,
    pub house_number: i32,
    pub is_in_domicile: bool,
    pub is_in_exaltation: bool,
    pub is_in_fall: bool,
    pub is_ruler_of_asc: bool,
    pub condition_label: String,
    pub bound_ruler: String,
    pub triplicity_day_ruler: String,
    pub triplicity_night_ruler: String,
    pub triplicity_participating_ruler: String,
    pub is_in_triplicity: bool,
}

impl From<HellenisticPlanetCondition> for FfiHellenisticPlanetCondition {
    fn from(c: HellenisticPlanetCondition) -> Self {
        Self {
            name: c.name,
            longitude: c.longitude,
            sign_index: i32::from(c.sign_index),
            sign_degree: c.sign_degree,
            house_number: i32::from(c.house_number),
            is_in_domicile: c.is_in_domicile,
            is_in_exaltation: c.is_in_exaltation,
            is_in_fall: c.is_in_fall,
            is_ruler_of_asc: c.is_ruler_of_asc,
            condition_label: c.condition_label,
            bound_ruler: c.bound_ruler,
            triplicity_day_ruler: c.triplicity_day_ruler,
            triplicity_night_ruler: c.triplicity_night_ruler,
            triplicity_participating_ruler: c.triplicity_participating_ruler,
            is_in_triplicity: c.is_in_triplicity,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiHellenisticAnglePoints {
    pub ascendant: f64,
    pub ascendant_sign: i32,
    pub ascendant_degree: f64,
    pub midheaven: f64,
    pub midheaven_sign: i32,
    pub midheaven_degree: f64,
    pub midheaven_house: i32,
    pub is_mc_in_10th: bool,
}

impl From<HellenisticAnglePoints> for FfiHellenisticAnglePoints {
    fn from(a: HellenisticAnglePoints) -> Self {
        Self {
            ascendant: a.ascendant,
            ascendant_sign: i32::from(a.ascendant_sign),
            ascendant_degree: a.ascendant_degree,
            midheaven: a.midheaven,
            midheaven_sign: i32::from(a.midheaven_sign),
            midheaven_degree: a.midheaven_degree,
            midheaven_house: i32::from(a.midheaven_house),
            is_mc_in_10th: a.is_mc_in_10th,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiHellenisticData {
    pub planet_conditions: Vec<FfiHellenisticPlanetCondition>,
    pub lots: Vec<FfiArabicPart>,
    pub angles: FfiHellenisticAnglePoints,
    pub aspects: Vec<FfiTraditionalAspect>,
    pub fixed_star_conjunctions: Vec<FfiFixedStarConjunction>,
    pub prenatal_syzygy: Option<FfiPrenatalSyzygy>,
}

impl From<HellenisticData> for FfiHellenisticData {
    fn from(h: HellenisticData) -> Self {
        Self {
            planet_conditions: h.planet_conditions.into_iter().map(Into::into).collect(),
            lots: h.lots.into_iter().map(Into::into).collect(),
            angles: h.angles.into(),
            aspects: h.aspects.into_iter().map(Into::into).collect(),
            fixed_star_conjunctions: h.fixed_star_conjunctions.into_iter().map(Into::into).collect(),
            prenatal_syzygy: h.prenatal_syzygy.map(Into::into),
        }
    }
}
