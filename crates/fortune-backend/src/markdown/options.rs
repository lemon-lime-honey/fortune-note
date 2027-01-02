//! Section-level selective export options for Saju, Western, and Vedic Markdown reports.

use serde::{Deserialize, Serialize};

fn default_true() -> bool {
    true
}

macro_rules! define_all_true_options {
    (
        $(
            $(#[$meta:meta])*
            pub struct $Name:ident {
                $(pub $field:ident : bool,)+
            }
        )+
    ) => {
        $(
            $(#[$meta])*
            #[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
            pub struct $Name {
                $(
                    #[serde(default = "default_true")]
                    pub $field: bool,
                )+
            }

            impl Default for $Name {
                fn default() -> Self {
                    Self {
                        $($field: true,)+
                    }
                }
            }
        )+
    };
}

define_all_true_options! {
    /// Selective export switches for Saju Markdown reports (all `true` by default).
    pub struct SajuMarkdownOptions {
        pub include_meta: bool,
        pub include_pillars: bool,
        pub include_daeun: bool,
    }

    /// Selective export switches for Western Natal / Horary Markdown reports (all `true` by default).
    pub struct WesternMarkdownOptions {
        pub include_meta: bool,
        pub include_planets: bool,
        pub include_aspects: bool,
        pub include_dignities: bool,
        pub include_moon: bool,
        pub include_hours: bool,
        pub include_dynamic_aspects: bool,
        pub include_receptions: bool,
        pub include_stars: bool,
        pub include_parts: bool,
        pub include_profection: bool,
        pub include_returns: bool,
        pub include_progressions: bool,
        pub include_transits_directions: bool,
    }

    /// Selective export switches for Vedic Natal / Prashna Markdown reports (all `true` by default).
    pub struct VedicMarkdownOptions {
        pub include_meta: bool,
        pub include_rasi: bool,
        pub include_indicators: bool,
        pub include_vargas: bool,
        pub include_dasha: bool,
    }
}
