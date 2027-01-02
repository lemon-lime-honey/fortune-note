//! Arabic Parts (Lots) in Traditional Western Astrology.
//!
//! Based on Christian Astrology (1647) and classical Arabic/Hellenistic sources.

use serde::{Deserialize, Serialize};
use crate::celestial::longitude_to_sign_and_degree;
use super::dignity::{ClassicalPlanet, DOMICILE_RULERS};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct ArabicPart {
    pub name: String,
    pub longitude: f64,
    pub sign_index: u8,
    pub sign_degree: f64,
    pub house_number: u8,
    pub ruler: String,
    #[serde(default)]
    pub formula: String,
}

/// Bundled planetary and house context for Medieval Arabic Parts and Hellenistic Lots.
#[derive(Debug, Clone, Copy)]
pub struct LotCalcContext<'a> {
    pub ascendant: f64,
    pub sun_lon: f64,
    pub moon_lon: f64,
    pub mercury_lon: f64,
    pub venus_lon: f64,
    pub mars_lon: f64,
    pub jupiter_lon: f64,
    pub saturn_lon: f64,
    pub cusps: &'a [f64; 12],
    pub is_day_chart: bool,
    pub is_male: bool,
}

impl<'a> LotCalcContext<'a> {
    /// Construct a [`LotCalcContext`] by resolving the 7 classical planet longitudes from `(name, longitude)` pairs.
    pub fn from_planet_positions(
        ascendant: f64,
        planet_positions: &[(&str, f64)],
        cusps: &'a [f64; 12],
        is_day_chart: bool,
        is_male: bool,
    ) -> Self {
        let find_lon = |target: &str| -> f64 {
            planet_positions
                .iter()
                .find(|&&(name, _)| name == target)
                .map_or(0.0, |&(_, lon)| lon)
        };
        Self {
            ascendant,
            sun_lon: find_lon("Sun"),
            moon_lon: find_lon("Moon"),
            mercury_lon: find_lon("Mercury"),
            venus_lon: find_lon("Venus"),
            mars_lon: find_lon("Mars"),
            jupiter_lon: find_lon("Jupiter"),
            saturn_lon: find_lon("Saturn"),
            cusps,
            is_day_chart,
            is_male,
        }
    }

    fn planet_longitude(&self, planet: ClassicalPlanet) -> f64 {
        match planet {
            ClassicalPlanet::Sun => self.sun_lon,
            ClassicalPlanet::Moon => self.moon_lon,
            ClassicalPlanet::Mercury => self.mercury_lon,
            ClassicalPlanet::Venus => self.venus_lon,
            ClassicalPlanet::Mars => self.mars_lon,
            ClassicalPlanet::Jupiter => self.jupiter_lon,
            ClassicalPlanet::Saturn => self.saturn_lon,
        }
    }
}

fn planet_short_code(planet: ClassicalPlanet) -> &'static str {
    match planet {
        ClassicalPlanet::Sun => "SUN",
        ClassicalPlanet::Moon => "MON",
        ClassicalPlanet::Mercury => "MER",
        ClassicalPlanet::Venus => "VEN",
        ClassicalPlanet::Mars => "MAR",
        ClassicalPlanet::Jupiter => "JUP",
        ClassicalPlanet::Saturn => "SAT",
    }
}

fn sect_reversible_lot(
    ctx: &LotCalcContext<'_>,
    name: &str,
    day_add: f64,
    day_sub: f64,
    day_formula: &str,
    night_formula: &str,
) -> (f64, ArabicPart) {
    let (lon, formula) = if ctx.is_day_chart {
        ((ctx.ascendant + day_add - day_sub).rem_euclid(360.0), day_formula)
    } else {
        ((ctx.ascendant + day_sub - day_add).rem_euclid(360.0), night_formula)
    };
    (lon, create_part(name, lon, ctx.cusps, formula))
}

fn fortune_and_spirit(ctx: &LotCalcContext<'_>) -> ((f64, ArabicPart), (f64, ArabicPart)) {
    let fortune = sect_reversible_lot(
        ctx,
        "Part of Fortune",
        ctx.moon_lon,
        ctx.sun_lon,
        "ASC + MON - SUN",
        "ASC + SUN - MON",
    );
    let spirit = sect_reversible_lot(
        ctx,
        "Part of Spirit",
        ctx.sun_lon,
        ctx.moon_lon,
        "ASC + SUN - MON",
        "ASC + MON - SUN",
    );
    (fortune, spirit)
}

fn build_substance_part(ctx: &LotCalcContext<'_>, house2_point: f64, point_code: &str) -> ArabicPart {
    let (sign_idx, _) = longitude_to_sign_and_degree(house2_point);
    let ruler_planet = DOMICILE_RULERS[sign_idx as usize];
    let ruler_lon = ctx.planet_longitude(ruler_planet);
    let lon = (ctx.ascendant + house2_point - ruler_lon).rem_euclid(360.0);
    let formula = format!("ASC + {} - {}", point_code, planet_short_code(ruler_planet));
    create_part("Part of Substance", lon, ctx.cusps, &formula)
}

/// Compute William Lilly / Arabic Parts from a bundled [`LotCalcContext`].
pub fn calculate_arabic_parts_from_context(ctx: &LotCalcContext<'_>) -> Vec<ArabicPart> {
    let mut parts = Vec::with_capacity(10);
    let ((fortune_lon, fortune_part), (spirit_lon, spirit_part)) = fortune_and_spirit(ctx);
    parts.push(fortune_part);
    parts.push(spirit_part);
    parts.push(sect_reversible_lot(ctx, "Lot of Eros", ctx.venus_lon, spirit_lon, "ASC + VEN - POS", "ASC + POS - VEN").1);
    parts.push(sect_reversible_lot(ctx, "Lot of Victory", ctx.jupiter_lon, spirit_lon, "ASC + JUP - POS", "ASC + POS - JUP").1);
    parts.push(sect_reversible_lot(ctx, "Lot of Necessity", fortune_lon, ctx.mercury_lon, "ASC + POF - MER", "ASC + MER - POF").1);
    parts.push(sect_reversible_lot(ctx, "Lot of Courage", fortune_lon, ctx.mars_lon, "ASC + POF - MAR", "ASC + MAR - POF").1);
    parts.push(sect_reversible_lot(ctx, "Lot of Nemesis", fortune_lon, ctx.saturn_lon, "ASC + POF - SAT", "ASC + SAT - POF").1);
    parts.push(build_substance_part(ctx, ctx.cusps[1], "C2"));

    let (marriage_lon, marriage_formula) = if ctx.is_male {
        ((ctx.ascendant + ctx.venus_lon - ctx.saturn_lon).rem_euclid(360.0), "ASC + VEN - SAT")
    } else {
        ((ctx.ascendant + ctx.saturn_lon - ctx.venus_lon).rem_euclid(360.0), "ASC + SAT - VEN")
    };
    parts.push(create_part("Part of Marriage", marriage_lon, ctx.cusps, marriage_formula));
    parts.push(sect_reversible_lot(ctx, "Part of Sickness", ctx.mars_lon, ctx.saturn_lon, "ASC + MAR - SAT", "ASC + SAT - MAR").1);
    parts
}

/// Calculate authentic Hellenistic Lots for Whole Sign charts according to Vettius Valens
/// (Anthologies Book II Ch. 18–38 & Book IV) from a bundled [`LotCalcContext`].
pub fn calculate_hellenistic_lots_from_context(ctx: &LotCalcContext<'_>) -> Vec<ArabicPart> {
    let mut lots = Vec::with_capacity(13);
    let ((fortune_lon, fortune_part), (spirit_lon, spirit_part)) = fortune_and_spirit(ctx);
    lots.push(fortune_part);
    lots.push(spirit_part);
    lots.push(sect_reversible_lot(ctx, "Lot of Eros", spirit_lon, fortune_lon, "ASC + POS - POF", "ASC + POF - POS").1);
    lots.push(sect_reversible_lot(ctx, "Lot of Necessity", fortune_lon, spirit_lon, "ASC + POF - POS", "ASC + POS - POF").1);
    lots.push(sect_reversible_lot(ctx, "Lot of Courage", ctx.mars_lon, ctx.sun_lon, "ASC + MAR - SUN", "ASC + SUN - MAR").1);

    let victory_lon = (fortune_lon + 300.0).rem_euclid(360.0);
    lots.push(create_part("Lot of Victory", victory_lon, ctx.cusps, "POF + 300° (11th from Fortune)"));
    lots.push(sect_reversible_lot(ctx, "Lot of Nemesis", fortune_lon, ctx.saturn_lon, "ASC + POF - SAT", "ASC + SAT - POF").1);

    let second_house_point = (ctx.ascendant + 30.0).rem_euclid(360.0);
    lots.push(build_substance_part(ctx, second_house_point, "H2"));

    let marriage_men_lon = (ctx.ascendant + ctx.venus_lon - ctx.sun_lon).rem_euclid(360.0);
    lots.push(create_part("Lot of Marriage (Men)", marriage_men_lon, ctx.cusps, "ASC + VEN - SUN"));

    let marriage_women_lon = (ctx.ascendant + ctx.mars_lon - ctx.moon_lon).rem_euclid(360.0);
    lots.push(create_part("Lot of Marriage (Women)", marriage_women_lon, ctx.cusps, "ASC + MAR - MON"));

    lots.push(sect_reversible_lot(ctx, "Part of Marriage", ctx.venus_lon, ctx.jupiter_lon, "ASC + VEN - JUP", "ASC + JUP - VEN").1);

    let arc_f_to_s = (spirit_lon - fortune_lon).rem_euclid(360.0);
    let (basis_lon, basis_formula) = if arc_f_to_s <= 180.0 {
        ((ctx.ascendant + arc_f_to_s).rem_euclid(360.0), "ASC + POS - POF (<180°)")
    } else {
        let arc_s_to_f = (fortune_lon - spirit_lon).rem_euclid(360.0);
        ((ctx.ascendant + arc_s_to_f).rem_euclid(360.0), "ASC + POF - POS (<180°)")
    };
    lots.push(create_part("Lot of Basis", basis_lon, ctx.cusps, basis_formula));

    let (exalt_lon, exalt_formula) = if ctx.is_day_chart {
        ((ctx.ascendant + 19.0 - ctx.sun_lon).rem_euclid(360.0), "ASC + 19°Ari - SUN")
    } else {
        ((ctx.ascendant + 33.0 - ctx.moon_lon).rem_euclid(360.0), "ASC + 3°Tau - MON")
    };
    lots.push(create_part("Lot of Exaltation", exalt_lon, ctx.cusps, exalt_formula));

    lots
}

fn create_part(name: &str, lon: f64, cusps: &[f64; 12], formula: &str) -> ArabicPart {
    let norm_lon = lon.rem_euclid(360.0);
    let (sign_index, sign_degree) = longitude_to_sign_and_degree(norm_lon);
    let ruler = DOMICILE_RULERS[sign_index as usize].name().to_string();
    let house_number = super::determine_house(norm_lon, cusps);

    ArabicPart {
        name: name.to_string(),
        longitude: norm_lon,
        sign_index,
        sign_degree,
        house_number,
        ruler,
        formula: formula.to_string(),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    const WHOLE_SIGN_CUSPS: [f64; 12] = [
        0.0, 30.0, 60.0, 90.0, 120.0, 150.0,
        180.0, 210.0, 240.0, 270.0, 300.0, 330.0,
    ];

    fn sample_ctx(
        ascendant: f64,
        lons: [f64; 7],
        is_day_chart: bool,
    ) -> LotCalcContext<'static> {
        LotCalcContext {
            ascendant,
            sun_lon: lons[0],
            moon_lon: lons[1],
            mercury_lon: lons[2],
            venus_lon: lons[3],
            mars_lon: lons[4],
            jupiter_lon: lons[5],
            saturn_lon: lons[6],
            cusps: &WHOLE_SIGN_CUSPS,
            is_day_chart,
            is_male: true,
        }
    }

    #[test]
    fn test_part_of_substance_and_sickness() {
        // Cusp 2 is 30.0 (Taurus 0°), Domicile ruler of Taurus is Venus (45.0)
        let lons = [50.0, 100.0, 60.0, 45.0, 80.0, 120.0, 200.0];
        let parts_day = calculate_arabic_parts_from_context(&sample_ctx(10.0, lons, true));
        let parts_night = calculate_arabic_parts_from_context(&sample_ctx(10.0, lons, false));

        let substance = parts_day.iter().find(|p| p.name == "Part of Substance").unwrap();
        // Substance: ASC (10) + Cusp2 (30) - Venus (45) = -5 -> 355
        assert!((substance.longitude - 355.0).abs() < 1e-6);
        assert_eq!(substance.formula, "ASC + C2 - VEN");

        let sickness_day = parts_day.iter().find(|p| p.name == "Part of Sickness").unwrap();
        let sickness_night = parts_night.iter().find(|p| p.name == "Part of Sickness").unwrap();
        // Day sickness: ASC (10) + Mars (80) - Saturn (200) = -110 -> 250
        // Night sickness: ASC (10) + Saturn (200) - Mars (80) = 130
        assert!((sickness_day.longitude - 250.0).abs() < 1e-6);
        assert_eq!(sickness_day.formula, "ASC + MAR - SAT");
        assert!((sickness_night.longitude - 130.0).abs() < 1e-6);
        assert_eq!(sickness_night.formula, "ASC + SAT - MAR");
        assert_ne!(sickness_day.longitude, sickness_night.longitude);
    }

    #[test]
    fn test_valens_13_hellenistic_lots() {
        let lons = [45.0, 105.0, 50.0, 30.0, 90.0, 120.0, 210.0];
        let lots_day = calculate_hellenistic_lots_from_context(&sample_ctx(15.0, lons, true));
        let lots_night = calculate_hellenistic_lots_from_context(&sample_ctx(15.0, lons, false));

        assert_eq!(lots_day.len(), 13);
        assert_eq!(lots_night.len(), 13);

        // Fortune Day: 15 + 105 - 45 = 75.0, Spirit Day: 15 + 45 - 105 = 315.0
        let pof_day = lots_day.iter().find(|p| p.name == "Part of Fortune").unwrap();
        let pos_day = lots_day.iter().find(|p| p.name == "Part of Spirit").unwrap();
        assert!((pof_day.longitude - 75.0).abs() < 1e-6);
        assert!((pos_day.longitude - 315.0).abs() < 1e-6);

        // Lot of Eros (Valens Day: ASC + Spirit - Fortune = 15 + 315 - 75 = 255.0)
        let eros_day = lots_day.iter().find(|p| p.name == "Lot of Eros").unwrap();
        assert!((eros_day.longitude - 255.0).abs() < 1e-6);

        // Lot of Victory (Valens: 11th sign from Fortune = POF + 300° = 75 + 300 = 15.0)
        let victory_day = lots_day.iter().find(|p| p.name == "Lot of Victory").unwrap();
        assert!((victory_day.longitude - 15.0).abs() < 1e-6);

        // Lot of Basis (shortest arc between Fortune 75° and Spirit 315° is 120° from Spirit to Fortune -> ASC + 120° = 135.0)
        let basis_day = lots_day.iter().find(|p| p.name == "Lot of Basis").unwrap();
        assert!((basis_day.longitude - 135.0).abs() < 1e-6);

        // Lot of Exaltation (Day: ASC + 19°Ari - Sun = 15 + 19 - 45 = 349.0; Night: ASC + 3°Tau (33°) - Moon = 15 + 33 - 105 = 303.0)
        let exalt_day = lots_day.iter().find(|p| p.name == "Lot of Exaltation").unwrap();
        let exalt_night = lots_night.iter().find(|p| p.name == "Lot of Exaltation").unwrap();
        assert!((exalt_day.longitude - 349.0).abs() < 1e-6);
        assert!((exalt_night.longitude - 303.0).abs() < 1e-6);
    }
}
