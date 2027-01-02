//! Divisional charts (Vargas: 16 BPHS Shodashavarga + D6, D8, D11).

use serde::{Deserialize, Serialize};
use std::collections::BTreeMap;
use vedaksha::math::angle::normalize_degrees;

use crate::celestial::whole_sign_house_from;
use super::{VargaChart, VargaPlacement, VedicPlanet};

/// Supported divisional charts in Fortune Note (16 BPHS Shodashavarga + D6, D8, D11).
#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord, Hash, Serialize, Deserialize)]
pub enum VargaDivision {
    D1, D2, D3, D4, D6, D7, D8, D9, D10, D11, D12, D16, D20, D24, D27, D30, D40, D45, D60,
}

impl VargaDivision {
    pub const ALL: [VargaDivision; 19] = [
        Self::D1, Self::D2, Self::D3, Self::D4, Self::D6, Self::D7, Self::D8, Self::D9,
        Self::D10, Self::D11, Self::D12, Self::D16, Self::D20, Self::D24, Self::D27,
        Self::D30, Self::D40, Self::D45, Self::D60,
    ];

    pub fn title(self) -> &'static str {
        const TITLES: [(VargaDivision, &str); 19] = [
            (VargaDivision::D1, "Rasi (D1)"),
            (VargaDivision::D2, "Hora (D2)"),
            (VargaDivision::D3, "Drekkana (D3)"),
            (VargaDivision::D4, "Chaturthamsha (D4)"),
            (VargaDivision::D6, "Shashthamsha (D6)"),
            (VargaDivision::D7, "Saptamsha (D7)"),
            (VargaDivision::D8, "Ashtamamsha (D8)"),
            (VargaDivision::D9, "Navamsha (D9)"),
            (VargaDivision::D10, "Dashamsha (D10)"),
            (VargaDivision::D11, "Rudramsha (D11)"),
            (VargaDivision::D12, "Dwadashamsha (D12)"),
            (VargaDivision::D16, "Shodashamsha (D16)"),
            (VargaDivision::D20, "Vimshamsha (D20)"),
            (VargaDivision::D24, "Chaturvimshamsha (D24)"),
            (VargaDivision::D27, "Saptavimshamsha (D27)"),
            (VargaDivision::D30, "Trimshamsha (D30)"),
            (VargaDivision::D40, "Khavedamsha (D40)"),
            (VargaDivision::D45, "Akshavedamsha (D45)"),
            (VargaDivision::D60, "Shashtiamsha (D60)"),
        ];
        TITLES.iter().find(|(d, _)| *d == self).map_or("Varga", |(_, t)| *t)
    }
}

#[derive(Clone, Copy)]
enum UniformVargaRule {
    Hora,
    StepFromSelf(u8),
    OddEvenBase(u8, u8),
    OddEvenOffset(u8, u8),
    ModalityBase([u8; 3]),
    ModalityOffset([u8; 3]),
    ElementBase([u8; 4]),
    ReverseFromAries,
}

#[derive(Clone, Copy)]
struct UniformVargaSpec {
    divisions: u8,
    rule: UniformVargaRule,
}

fn uniform_varga_spec(div: VargaDivision) -> UniformVargaSpec {
    use UniformVargaRule::*;
    const SPECS: [(VargaDivision, UniformVargaSpec); 17] = [
        (VargaDivision::D2, UniformVargaSpec { divisions: 2, rule: Hora }),
        (VargaDivision::D3, UniformVargaSpec { divisions: 3, rule: StepFromSelf(4) }),
        (VargaDivision::D4, UniformVargaSpec { divisions: 4, rule: StepFromSelf(3) }),
        (VargaDivision::D6, UniformVargaSpec { divisions: 6, rule: OddEvenBase(0, 6) }),
        (VargaDivision::D7, UniformVargaSpec { divisions: 7, rule: OddEvenOffset(0, 6) }),
        (VargaDivision::D8, UniformVargaSpec { divisions: 8, rule: ModalityBase([0, 8, 4]) }),
        (VargaDivision::D9, UniformVargaSpec { divisions: 9, rule: ModalityOffset([0, 8, 4]) }),
        (VargaDivision::D10, UniformVargaSpec { divisions: 10, rule: OddEvenOffset(0, 8) }),
        (VargaDivision::D11, UniformVargaSpec { divisions: 11, rule: ReverseFromAries }),
        (VargaDivision::D12, UniformVargaSpec { divisions: 12, rule: StepFromSelf(1) }),
        (VargaDivision::D16, UniformVargaSpec { divisions: 16, rule: ModalityBase([0, 4, 8]) }),
        (VargaDivision::D20, UniformVargaSpec { divisions: 20, rule: ModalityBase([0, 8, 4]) }),
        (VargaDivision::D24, UniformVargaSpec { divisions: 24, rule: OddEvenBase(4, 3) }),
        (VargaDivision::D27, UniformVargaSpec { divisions: 27, rule: ElementBase([0, 3, 6, 9]) }),
        (VargaDivision::D40, UniformVargaSpec { divisions: 40, rule: OddEvenBase(0, 6) }),
        (VargaDivision::D45, UniformVargaSpec { divisions: 45, rule: ModalityBase([0, 4, 8]) }),
        (VargaDivision::D60, UniformVargaSpec { divisions: 60, rule: StepFromSelf(1) }),
    ];
    SPECS
        .iter()
        .find(|(d, _)| *d == div)
        .map(|(_, s)| *s)
        .unwrap_or(UniformVargaSpec { divisions: 1, rule: StepFromSelf(0) })
}

fn apply_uniform_varga_rule(sign_idx: u8, part: u8, rule: UniformVargaRule) -> u8 {
    let is_odd = sign_idx.is_multiple_of(2);
    match rule {
        UniformVargaRule::Hora => if is_odd == (part == 0) { 4 } else { 3 },
        UniformVargaRule::StepFromSelf(step) => (sign_idx + part * step) % 12,
        UniformVargaRule::OddEvenBase(odd, even) => ((if is_odd { odd } else { even }) + part) % 12,
        UniformVargaRule::OddEvenOffset(odd, even) => (sign_idx + (if is_odd { odd } else { even }) + part) % 12,
        UniformVargaRule::ModalityBase(bases) => (bases[(sign_idx % 3) as usize] + part) % 12,
        UniformVargaRule::ModalityOffset(offs) => (sign_idx + offs[(sign_idx % 3) as usize] + part) % 12,
        UniformVargaRule::ElementBase(bases) => (bases[(sign_idx % 4) as usize] + part) % 12,
        UniformVargaRule::ReverseFromAries => ((12 - sign_idx) % 12 + part) % 12,
    }
}

const BOUNDARY_EPSILON_DEG: f64 = 1e-12;
const MAX_DEG_IN_SIGN: f64 = 30.0 - 1e-12;

#[inline]
fn clamp_half_open_sign_degree(deg: f64) -> f64 {
    if deg.abs() < BOUNDARY_EPSILON_DEG {
        0.0
    } else if deg >= 30.0 - BOUNDARY_EPSILON_DEG {
        MAX_DEG_IN_SIGN
    } else {
        deg.clamp(0.0, MAX_DEG_IN_SIGN)
    }
}

#[inline]
fn invert_reversed_sign_degree(deg: f64) -> f64 {
    clamp_half_open_sign_degree(30.0 - deg)
}

#[inline]
fn normalize_sidereal_sign_and_pos(sidereal_lon: f64) -> (u8, f64) {
    let mut norm = normalize_degrees(sidereal_lon);
    if (360.0 - norm) < BOUNDARY_EPSILON_DEG {
        norm = 0.0;
    }
    let raw_sign = norm / 30.0;
    let rounded_sign = raw_sign.round();
    let snapped = if (raw_sign - rounded_sign).abs() < BOUNDARY_EPSILON_DEG {
        if rounded_sign >= 12.0 { 0.0 } else { rounded_sign }
    } else {
        raw_sign.floor()
    };
    let sign_idx = (snapped.max(0.0) as u8) % 12;
    let raw_pos = if rounded_sign >= 12.0 && (raw_sign - rounded_sign).abs() < BOUNDARY_EPSILON_DEG {
        0.0
    } else {
        norm - (sign_idx as f64 * 30.0)
    };
    (sign_idx, clamp_half_open_sign_degree(raw_pos))
}

#[inline]
fn uniform_varga_part_and_degree(pos_in_sign: f64, n: u8) -> (u8, f64) {
    let clamped = clamp_half_open_sign_degree(pos_in_sign);
    let scaled = clamped * f64::from(n);
    let raw_part = scaled / 30.0;
    let rounded = raw_part.round();
    let snapped = if (raw_part - rounded).abs() < BOUNDARY_EPSILON_DEG && rounded < f64::from(n) {
        rounded
    } else {
        raw_part.floor()
    };
    let part = (snapped.max(0.0) as u8).min(n.saturating_sub(1));
    let degree = clamp_half_open_sign_degree(scaled - (f64::from(part) * 30.0));
    (part, degree)
}

fn trimshamsha_sign_and_degree(sign_idx: u8, pos_in_sign: f64) -> (u8, f64) {
    // BPHS Ch. 6: Odd signs — Mars 0..5 (Aries=0), Saturn 5..10 (Aquarius=10),
    // Jupiter 10..18 (Sagittarius=8), Mercury 18..25 (Gemini=2), Venus 25..30 (Libra=6).
    const ODD_SEGMENTS: [(f64, u8, f64, f64); 5] = [
        (5.0, 0, 0.0, 5.0),
        (10.0, 10, 5.0, 5.0),
        (18.0, 8, 10.0, 8.0),
        (25.0, 2, 18.0, 7.0),
        (30.0, 6, 25.0, 5.0),
    ];
    // Even signs (reversed order): Venus 0..5 (Taurus=1), Mercury 5..12 (Virgo=5),
    // Jupiter 12..20 (Pisces=11), Saturn 20..25 (Capricorn=9), Mars 25..30 (Scorpio=7).
    const EVEN_SEGMENTS: [(f64, u8, f64, f64); 5] = [
        (5.0, 1, 0.0, 5.0),
        (12.0, 5, 5.0, 7.0),
        (20.0, 11, 12.0, 8.0),
        (25.0, 9, 20.0, 5.0),
        (30.0, 7, 25.0, 5.0),
    ];
    let is_odd = sign_idx.is_multiple_of(2);
    let segments = if is_odd { &ODD_SEGMENTS } else { &EVEN_SEGMENTS };
    let (_, sign, start, span) = segments
        .iter()
        .copied()
        .find(|&(upper, _, _, _)| pos_in_sign < upper - BOUNDARY_EPSILON_DEG)
        .unwrap_or(segments[4]);
    let scaled_deg = clamp_half_open_sign_degree(((pos_in_sign - start).max(0.0) / span) * 30.0);
    let degree = if is_odd {
        scaled_deg
    } else {
        invert_reversed_sign_degree(scaled_deg)
    };
    (sign, degree)
}

/// Computes the divisional sign index (0..11) and normalized degree in that sign `[0.0, 30.0)`.
pub fn calculate_varga_sign_and_degree(sidereal_lon: f64, div: VargaDivision) -> (u8, f64) {
    let (sign_idx, pos_in_sign) = normalize_sidereal_sign_and_pos(sidereal_lon);

    match div {
        VargaDivision::D1 => (sign_idx, pos_in_sign),
        VargaDivision::D30 => trimshamsha_sign_and_degree(sign_idx, pos_in_sign),
        other => {
            let spec = uniform_varga_spec(other);
            let (part, raw_deg) = uniform_varga_part_and_degree(pos_in_sign, spec.divisions);
            let degree = if other == VargaDivision::D2 && !sign_idx.is_multiple_of(2) {
                invert_reversed_sign_degree(raw_deg)
            } else {
                raw_deg
            };
            (apply_uniform_varga_rule(sign_idx, part, spec.rule), degree)
        }
    }
}

/// Computes the divisional sign index (0..11) for any supported varga division.
pub fn calculate_varga_sign(sidereal_lon: f64, div: VargaDivision) -> u8 {
    calculate_varga_sign_and_degree(sidereal_lon, div).0
}

pub(crate) fn build_all_varga_charts(
    lagna_sidereal: f64,
    planets: &[VedicPlanet],
) -> BTreeMap<VargaDivision, VargaChart> {
    let mut vargas = BTreeMap::new();
    for div in VargaDivision::ALL {
        let (v_lagna, _) = calculate_varga_sign_and_degree(lagna_sidereal, div);

        let placements = planets
            .iter()
            .map(|p| {
                let (p_sign, p_degree) = calculate_varga_sign_and_degree(p.sidereal_longitude, div);
                let house = whole_sign_house_from(v_lagna, p_sign);
                VargaPlacement {
                    planet_name: p.name.clone(),
                    sign_index: p_sign,
                    sign_degree: p_degree,
                    house,
                    is_retrograde: p.is_retrograde,
                }
            })
            .collect();

        vargas.insert(div, VargaChart { division: div, lagna_sign: v_lagna, placements });
    }
    vargas
}
