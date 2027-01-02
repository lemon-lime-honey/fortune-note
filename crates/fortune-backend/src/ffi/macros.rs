//! Declarative FFI enum and record conversion macros to eliminate repetitive `impl From` boilerplate.

macro_rules! impl_ffi_enum_from {
    ($src:ty => $dst:ty { $($src_var:ident => $dst_var:ident),+ $(,)? }) => {
        impl From<$src> for $dst {
            fn from(v: $src) -> Self {
                match v {
                    $(<$src>::$src_var => <$dst>::$dst_var,)+
                }
            }
        }
    };
    (both: $a:ty, $b:ty { $($var:ident),+ $(,)? }) => {
        impl_ffi_enum_from!($a => $b { $($var => $var),+ });
        impl_ffi_enum_from!($b => $a { $($var => $var),+ });
    };
}

macro_rules! impl_ffi_record_from {
    (
        $src:ty => $dst:ty, |$v:ident| {
            $(copy: [$($copy_field:ident),* $(,)?],)?
            $(i32_from: [$($i32_field:ident),* $(,)?],)?
            $(as_i32: [$($as_i32_field:ident),* $(,)?],)?
            $(into: [$($into_field:ident),* $(,)?],)?
            $(opt_into: [$($opt_field:ident),* $(,)?],)?
            $(vec_into: [$($vec_field:ident),* $(,)?],)?
            $(map: { $($custom_field:ident : $custom_expr:expr),* $(,)? } $(,)?)?
        }
    ) => {
        impl From<$src> for $dst {
            fn from($v: $src) -> Self {
                Self {
                    $($($copy_field: $v.$copy_field,)*)?
                    $($($i32_field: i32::from($v.$i32_field),)*)?
                    $($($as_i32_field: $v.$as_i32_field as i32,)*)?
                    $($($into_field: $v.$into_field.into(),)*)?
                    $($($opt_field: $v.$opt_field.map(Into::into),)*)?
                    $($($vec_field: $v.$vec_field.into_iter().map(Into::into).collect(),)*)?
                    $($($custom_field: $custom_expr,)*)?
                }
            }
        }
    };
}
