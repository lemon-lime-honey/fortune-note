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

impl_ffi_record_from!(HellenisticPlanetCondition => FfiHellenisticPlanetCondition, |c| {
    copy: [
        name, longitude, sign_degree, is_in_domicile, is_in_exaltation, is_in_fall,
        is_ruler_of_asc, condition_label, bound_ruler, triplicity_day_ruler,
        triplicity_night_ruler, triplicity_participating_ruler, is_in_triplicity,
    ],
    i32_from: [sign_index, house_number],
});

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

impl_ffi_record_from!(HellenisticAnglePoints => FfiHellenisticAnglePoints, |a| {
    copy: [ascendant, ascendant_degree, midheaven, midheaven_degree, is_mc_in_10th],
    i32_from: [ascendant_sign, midheaven_sign, midheaven_house],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiHellenisticData {
    pub planet_conditions: Vec<FfiHellenisticPlanetCondition>,
    pub lots: Vec<FfiArabicPart>,
    pub angles: FfiHellenisticAnglePoints,
    pub aspects: Vec<FfiTraditionalAspect>,
    pub fixed_star_conjunctions: Vec<FfiFixedStarConjunction>,
    pub prenatal_syzygy: Option<FfiPrenatalSyzygy>,
}

impl_ffi_record_from!(HellenisticData => FfiHellenisticData, |h| {
    into: [angles],
    opt_into: [prenatal_syzygy],
    vec_into: [planet_conditions, lots, aspects, fixed_star_conjunctions],
});
