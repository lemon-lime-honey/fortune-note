//! Typed UniFFI Enums and Records for Western Tropical charts, CalculationOptions, Combined outputs, and Horary bundles.

use fortune_core::{
    longitude_to_sign_and_degree, DashaYearType, FortuneCalculationOutput, NodeMode,
    SiderealAyanamsha, VedicKarakaScheme, WesternAspect, WesternCalculationOutput, WesternChart,
    WesternHouseSystem, WesternNode, WesternPlanet, WesternTradition, ZiHourMode,
};

use crate::models::{CalculationOptions, HoraryDetailBundle};
use super::types_crud_saju::{FfiHoraryQuestion, FfiSajuChart};
use super::types_hellenistic::FfiHellenisticData;
use super::types_traditional::FfiWesternTraditionalData;
use super::types_vedic::FfiVedicChart;

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, uniffi::Enum)]
pub enum FfiWesternHouseSystem {
    #[default]
    Regiomontanus,
    WholeSign,
}

impl_ffi_enum_from!(both: WesternHouseSystem, FfiWesternHouseSystem { Regiomontanus, WholeSign });

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, uniffi::Enum)]
pub enum FfiWesternTradition {
    #[default]
    Medieval,
    Hellenistic,
}

impl_ffi_enum_from!(both: WesternTradition, FfiWesternTradition { Medieval, Hellenistic });

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, uniffi::Enum)]
pub enum FfiNodeMode {
    #[default]
    True,
    Mean,
}

impl_ffi_enum_from!(FfiNodeMode => NodeMode { True => True, Mean => Mean });

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, uniffi::Enum)]
pub enum FfiSiderealAyanamsha {
    #[default]
    TrueLahiri,
    FaganBradley,
    Krishnamurti,
    Raman,
    Yukteshwar,
}

impl_ffi_enum_from!(FfiSiderealAyanamsha => SiderealAyanamsha {
    TrueLahiri => TrueLahiri,
    FaganBradley => FaganBradley,
    Krishnamurti => Krishnamurti,
    Raman => Raman,
    Yukteshwar => Yukteshwar,
});

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, uniffi::Enum)]
pub enum FfiDashaYearType {
    #[default]
    Solar3652425,
    Julian36525,
    Sidereal36525636,
    Savana360,
}

impl_ffi_enum_from!(FfiDashaYearType => DashaYearType {
    Solar3652425 => Solar365_2425,
    Julian36525 => Julian365_25,
    Sidereal36525636 => Sidereal365_25636,
    Savana360 => Savana360,
});

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, uniffi::Enum)]
pub enum FfiVedicKarakaScheme {
    #[default]
    Seven,
    Eight,
}

impl_ffi_enum_from!(FfiVedicKarakaScheme => VedicKarakaScheme { Seven => Seven, Eight => Eight });

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, uniffi::Enum)]
pub enum FfiZiHourMode {
    #[default]
    NextDayAt23,
    MidnightAt00,
}

impl_ffi_enum_from!(FfiZiHourMode => ZiHourMode {
    NextDayAt23 => NextDayAt23,
    MidnightAt00 => MidnightAt00,
});

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, uniffi::Record)]
pub struct FfiCalculationOptions {
    pub western_house_system: Option<FfiWesternHouseSystem>,
    pub western_tradition: Option<FfiWesternTradition>,
    pub node_mode: Option<FfiNodeMode>,
    pub ayanamsha: Option<FfiSiderealAyanamsha>,
    pub dasha_year_type: Option<FfiDashaYearType>,
    pub karaka_scheme: Option<FfiVedicKarakaScheme>,
    pub zi_hour_mode: Option<FfiZiHourMode>,
    pub apply_equation_of_time: Option<bool>,
}

impl_ffi_record_from!(FfiCalculationOptions => CalculationOptions, |o| {
    copy: [apply_equation_of_time],
    opt_into: [
        western_house_system, western_tradition, node_mode, ayanamsha,
        dasha_year_type, karaka_scheme, zi_hour_mode,
    ],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiWesternPlanet {
    pub name: String,
    pub longitude: f64,
    pub sign_index: i32,
    pub sign_degree: f64,
    pub house_number: i32,
    pub is_retrograde: bool,
    pub speed: f64,
    pub latitude: f64,
}

impl_ffi_record_from!(WesternPlanet => FfiWesternPlanet, |p| {
    copy: [name, longitude, sign_degree, is_retrograde, speed, latitude],
    i32_from: [sign_index, house_number],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiWesternNode {
    pub name: String,
    pub longitude: f64,
    pub sign_index: i32,
    pub sign_degree: f64,
    pub house_number: i32,
    pub is_retrograde: bool,
}

impl_ffi_record_from!(WesternNode => FfiWesternNode, |n| {
    copy: [name, longitude, sign_degree, is_retrograde],
    i32_from: [sign_index, house_number],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiWesternAspect {
    pub planet1: String,
    pub planet2: String,
    pub aspect_type: String,
    pub exact_angle: f64,
    pub actual_angle: f64,
    pub orb: f64,
    pub is_applying: bool,
}

impl_ffi_record_from!(WesternAspect => FfiWesternAspect, |a| {
    copy: [planet1, planet2, aspect_type, exact_angle, actual_angle, orb, is_applying],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiWesternChart {
    pub ascendant: f64,
    pub midheaven: f64,
    pub house_cusps: Vec<f64>,
    pub house_cusp_rulers: Vec<String>,
    pub house_system: FfiWesternHouseSystem,
    pub house_system_label: String,
    pub tradition: FfiWesternTradition,
    pub planets: Vec<FfiWesternPlanet>,
    pub nodes: Vec<FfiWesternNode>,
    pub aspects: Vec<FfiWesternAspect>,
    pub traditional: Option<FfiWesternTraditionalData>,
    pub hellenistic: Option<FfiHellenisticData>,
}

impl From<WesternChart> for FfiWesternChart {
    fn from(c: WesternChart) -> Self {
        let house_cusp_rulers = c
            .house_cusps
            .iter()
            .map(|&cusp| {
                let (sign_idx, _) = longitude_to_sign_and_degree(cusp);
                fortune_core::western::dignity::domicile_ruler(sign_idx).name().to_string()
            })
            .collect();
        let house_system_label = c.house_system.display_name().to_string();
        Self {
            ascendant: c.ascendant,
            midheaven: c.midheaven,
            house_cusps: c.house_cusps.to_vec(),
            house_cusp_rulers,
            house_system: c.house_system.into(),
            house_system_label,
            tradition: c.tradition.into(),
            planets: c.planets.into_iter().map(Into::into).collect(),
            nodes: c.nodes.into_iter().map(Into::into).collect(),
            aspects: c.aspects.into_iter().map(Into::into).collect(),
            traditional: c.traditional.map(Into::into),
            hellenistic: c.hellenistic.map(Into::into),
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiWesternCalculationOutput {
    pub timezone_id: String,
    pub utc_offset_hours: f64,
    pub western: FfiWesternChart,
}

impl_ffi_record_from!(WesternCalculationOutput => FfiWesternCalculationOutput, |o| {
    copy: [timezone_id, utc_offset_hours],
    into: [western],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiFortuneCalculationOutput {
    pub timezone_id: String,
    pub utc_offset_hours: f64,
    pub utc_year: i32,
    pub utc_month: i32,
    pub utc_day: i32,
    pub utc_hour: i32,
    pub utc_minute: i32,
    pub utc_second: f64,
    pub western: FfiWesternChart,
    pub vedic: FfiVedicChart,
    pub saju: FfiSajuChart,
}

impl_ffi_record_from!(FortuneCalculationOutput => FfiFortuneCalculationOutput, |o| {
    copy: [timezone_id, utc_offset_hours, utc_year, utc_second],
    as_i32: [utc_month, utc_day, utc_hour, utc_minute],
    into: [western, vedic, saju],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiHoraryDetailBundle {
    pub horary: FfiHoraryQuestion,
    pub timezone_id: String,
    pub utc_offset_hours: f64,
    pub western: FfiWesternChart,
    pub vedic: FfiVedicChart,
    pub western_markdown: String,
    pub prashna_markdown: String,
}

impl_ffi_record_from!(HoraryDetailBundle => FfiHoraryDetailBundle, |b| {
    copy: [timezone_id, utc_offset_hours, western_markdown, prashna_markdown],
    into: [horary, western, vedic],
});
