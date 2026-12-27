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

impl From<WesternHouseSystem> for FfiWesternHouseSystem {
    fn from(s: WesternHouseSystem) -> Self {
        match s {
            WesternHouseSystem::Regiomontanus => Self::Regiomontanus,
            WesternHouseSystem::WholeSign => Self::WholeSign,
        }
    }
}

impl From<FfiWesternHouseSystem> for WesternHouseSystem {
    fn from(s: FfiWesternHouseSystem) -> Self {
        match s {
            FfiWesternHouseSystem::Regiomontanus => Self::Regiomontanus,
            FfiWesternHouseSystem::WholeSign => Self::WholeSign,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, uniffi::Enum)]
pub enum FfiWesternTradition {
    #[default]
    Medieval,
    Hellenistic,
}

impl From<WesternTradition> for FfiWesternTradition {
    fn from(t: WesternTradition) -> Self {
        match t {
            WesternTradition::Medieval => Self::Medieval,
            WesternTradition::Hellenistic => Self::Hellenistic,
        }
    }
}

impl From<FfiWesternTradition> for WesternTradition {
    fn from(t: FfiWesternTradition) -> Self {
        match t {
            FfiWesternTradition::Medieval => Self::Medieval,
            FfiWesternTradition::Hellenistic => Self::Hellenistic,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, uniffi::Enum)]
pub enum FfiNodeMode {
    #[default]
    True,
    Mean,
}

impl From<FfiNodeMode> for NodeMode {
    fn from(m: FfiNodeMode) -> Self {
        match m {
            FfiNodeMode::True => Self::True,
            FfiNodeMode::Mean => Self::Mean,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, uniffi::Enum)]
pub enum FfiSiderealAyanamsha {
    #[default]
    TrueLahiri,
    FaganBradley,
    Krishnamurti,
    Raman,
    Yukteshwar,
}

impl From<FfiSiderealAyanamsha> for SiderealAyanamsha {
    fn from(a: FfiSiderealAyanamsha) -> Self {
        match a {
            FfiSiderealAyanamsha::TrueLahiri => Self::TrueLahiri,
            FfiSiderealAyanamsha::FaganBradley => Self::FaganBradley,
            FfiSiderealAyanamsha::Krishnamurti => Self::Krishnamurti,
            FfiSiderealAyanamsha::Raman => Self::Raman,
            FfiSiderealAyanamsha::Yukteshwar => Self::Yukteshwar,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, uniffi::Enum)]
pub enum FfiDashaYearType {
    #[default]
    Solar3652425,
    Julian36525,
    Sidereal36525636,
    Savana360,
}

impl From<FfiDashaYearType> for DashaYearType {
    fn from(y: FfiDashaYearType) -> Self {
        match y {
            FfiDashaYearType::Solar3652425 => Self::Solar365_2425,
            FfiDashaYearType::Julian36525 => Self::Julian365_25,
            FfiDashaYearType::Sidereal36525636 => Self::Sidereal365_25636,
            FfiDashaYearType::Savana360 => Self::Savana360,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, uniffi::Enum)]
pub enum FfiVedicKarakaScheme {
    #[default]
    Seven,
    Eight,
}

impl From<FfiVedicKarakaScheme> for VedicKarakaScheme {
    fn from(s: FfiVedicKarakaScheme) -> Self {
        match s {
            FfiVedicKarakaScheme::Seven => Self::Seven,
            FfiVedicKarakaScheme::Eight => Self::Eight,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, uniffi::Enum)]
pub enum FfiZiHourMode {
    #[default]
    NextDayAt23,
    MidnightAt00,
}

impl From<FfiZiHourMode> for ZiHourMode {
    fn from(m: FfiZiHourMode) -> Self {
        match m {
            FfiZiHourMode::NextDayAt23 => Self::NextDayAt23,
            FfiZiHourMode::MidnightAt00 => Self::MidnightAt00,
        }
    }
}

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

impl From<FfiCalculationOptions> for CalculationOptions {
    fn from(o: FfiCalculationOptions) -> Self {
        Self {
            western_house_system: o.western_house_system.map(Into::into),
            western_tradition: o.western_tradition.map(Into::into),
            node_mode: o.node_mode.map(Into::into),
            ayanamsha: o.ayanamsha.map(Into::into),
            dasha_year_type: o.dasha_year_type.map(Into::into),
            karaka_scheme: o.karaka_scheme.map(Into::into),
            zi_hour_mode: o.zi_hour_mode.map(Into::into),
            apply_equation_of_time: o.apply_equation_of_time,
        }
    }
}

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

impl From<WesternPlanet> for FfiWesternPlanet {
    fn from(p: WesternPlanet) -> Self {
        Self {
            name: p.name,
            longitude: p.longitude,
            sign_index: i32::from(p.sign_index),
            sign_degree: p.sign_degree,
            house_number: i32::from(p.house_number),
            is_retrograde: p.is_retrograde,
            speed: p.speed,
            latitude: p.latitude,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiWesternNode {
    pub name: String,
    pub longitude: f64,
    pub sign_index: i32,
    pub sign_degree: f64,
    pub house_number: i32,
    pub is_retrograde: bool,
}

impl From<WesternNode> for FfiWesternNode {
    fn from(n: WesternNode) -> Self {
        Self {
            name: n.name,
            longitude: n.longitude,
            sign_index: i32::from(n.sign_index),
            sign_degree: n.sign_degree,
            house_number: i32::from(n.house_number),
            is_retrograde: n.is_retrograde,
        }
    }
}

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

impl From<WesternAspect> for FfiWesternAspect {
    fn from(a: WesternAspect) -> Self {
        Self {
            planet1: a.planet1,
            planet2: a.planet2,
            aspect_type: a.aspect_type,
            exact_angle: a.exact_angle,
            actual_angle: a.actual_angle,
            orb: a.orb,
            is_applying: a.is_applying,
        }
    }
}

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
                fortune_core::western::dignity::DOMICILE_RULERS[usize::from(sign_idx)]
                    .name()
                    .to_string()
            })
            .collect();
        Self {
            ascendant: c.ascendant,
            midheaven: c.midheaven,
            house_cusps: c.house_cusps.to_vec(),
            house_cusp_rulers,
            house_system: c.house_system.into(),
            house_system_label: c.house_system.display_name().to_string(),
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

impl From<WesternCalculationOutput> for FfiWesternCalculationOutput {
    fn from(o: WesternCalculationOutput) -> Self {
        Self {
            timezone_id: o.timezone_id,
            utc_offset_hours: o.utc_offset_hours,
            western: o.western.into(),
        }
    }
}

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

impl From<FortuneCalculationOutput> for FfiFortuneCalculationOutput {
    fn from(o: FortuneCalculationOutput) -> Self {
        Self {
            timezone_id: o.timezone_id,
            utc_offset_hours: o.utc_offset_hours,
            utc_year: o.utc_year,
            utc_month: o.utc_month as i32,
            utc_day: o.utc_day as i32,
            utc_hour: o.utc_hour as i32,
            utc_minute: o.utc_minute as i32,
            utc_second: o.utc_second,
            western: o.western.into(),
            vedic: o.vedic.into(),
            saju: o.saju.into(),
        }
    }
}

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

impl From<HoraryDetailBundle> for FfiHoraryDetailBundle {
    fn from(b: HoraryDetailBundle) -> Self {
        Self {
            horary: b.horary.into(),
            timezone_id: b.timezone_id,
            utc_offset_hours: b.utc_offset_hours,
            western: b.western.into(),
            vedic: b.vedic.into(),
            western_markdown: b.western_markdown,
            prashna_markdown: b.prashna_markdown,
        }
    }
}
