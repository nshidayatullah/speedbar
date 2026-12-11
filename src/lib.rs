//! Hitung dan format kecepatan serta pemakaian jaringan. Android hanya jadi tampilan.
use jni::objects::JClass;
use jni::sys::{jint, jlong, jstring};
use jni::JNIEnv;

/// ms > 0: kecepatan ("1.2 MB/s"); ms == 0: jumlah data ("1.2 MB").
pub fn format(bytes: i64, ms: i64) -> String {
    let (mut v, akhiran) = if ms > 0 {
        (bytes.max(0) as f64 * 1000.0 / ms as f64, "/s")
    } else {
        (bytes.max(0) as f64, "")
    };
    let satuan = ["B", "KB", "MB", "GB", "TB"];
    let mut i = 0;
    // 999.5 ke atas naik satuan supaya angka di ikon tidak pernah 4 digit
    while v >= 999.5 && i < satuan.len() - 1 {
        v /= 1024.0;
        i += 1;
    }
    let angka = if i > 0 && v < 9.95 { format!("{v:.1}") } else { format!("{v:.0}") };
    format!("{angka} {}{akhiran}", satuan[i])
}

/// Satu satuan bersama (ikut nilai terbesar), mulai dari kilo.
fn ringkas(nilai: &[(char, f64)], kelipatan: f64, satuan: [&str; 4]) -> String {
    let maks = nilai.iter().fold(0.0_f64, |m, n| m.max(n.1));
    let (mut i, mut bagi) = (0, kelipatan);
    while maks / bagi >= 999.5 && i < satuan.len() - 1 {
        bagi *= kelipatan;
        i += 1;
    }
    let teks: Vec<String> = nilai
        .iter()
        .map(|&(panah, v)| {
            let v = v / bagi;
            if i > 0 && v < 99.95 { format!("{panah}{v:.1}") } else { format!("{panah}{v:.0}") }
        })
        .collect();
    format!("{} {}", teks.join(" "), satuan[i])
}

/// Teks bar atas. Mode 0..2: data hari ini (keduanya, unduh, unggah);
/// 3..4: arah terbesar (bit, byte); 5..6: kedua arah (bit, byte).
pub fn tampil(mode: i32, turun: i64, naik: i64, ms: i64, hari_turun: i64, hari_naik: i64) -> String {
    let (ht, hn) = (hari_turun.max(0) as f64, hari_naik.max(0) as f64);
    let per_detik = |b: i64| b.max(0) as f64 * 1000.0 / ms.max(1) as f64;
    let (t, n) = (per_detik(turun), per_detik(naik));
    let data = ["KB", "MB", "GB", "TB"];
    let byte = ["KB/s", "MB/s", "GB/s", "TB/s"];
    let bit = ["Kb/s", "Mb/s", "Gb/s", "Tb/s"];
    let terbesar = |kali: f64| if n > t { [('↑', n * kali)] } else { [('↓', t * kali)] };
    match mode {
        0 => ringkas(&[('↓', ht), ('↑', hn)], 1024.0, data),
        1 => ringkas(&[('↓', ht)], 1024.0, data),
        2 => ringkas(&[('↑', hn)], 1024.0, data),
        3 => ringkas(&terbesar(8.0), 1000.0, bit),
        4 => ringkas(&terbesar(1.0), 1024.0, byte),
        5 => ringkas(&[('↓', t * 8.0), ('↑', n * 8.0)], 1000.0, bit),
        _ => ringkas(&[('↓', t), ('↑', n)], 1024.0, byte),
    }
}

fn ke_java(env: JNIEnv, s: String) -> jstring {
    env.new_string(s).map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_id_speedbar_Teks_format(env: JNIEnv, _c: JClass, bytes: jlong, ms: jlong) -> jstring {
    ke_java(env, format(bytes, ms))
}

#[no_mangle]
pub extern "system" fn Java_id_speedbar_Teks_tampil(
    env: JNIEnv, _c: JClass, mode: jint, turun: jlong, naik: jlong, ms: jlong, hari_turun: jlong, hari_naik: jlong,
) -> jstring {
    ke_java(env, tampil(mode, turun, naik, ms, hari_turun, hari_naik))
}

#[cfg(test)]
mod tests {
    use super::{format, tampil};

    #[test]
    fn satuan_dan_pembulatan() {
        assert_eq!(format(0, 1000), "0 B/s");
        assert_eq!(format(500, 500), "1.0 KB/s");
        assert_eq!(format(1_258_291, 1000), "1.2 MB/s");
        assert_eq!(format(1000 * 1024, 1000), "1.0 MB/s");
        assert_eq!(format(-5, 1000), "0 B/s"); // penghitung Android reset
        assert_eq!(format(3 * 1024 * 1024 * 1024, 0), "3.0 GB");
    }

    #[test]
    fn tujuh_pilihan() {
        let t = |m| tampil(m, 14 * 1024, 6 * 1024, 1000, 943_718, 1_782_579);
        assert_eq!(t(0), "↓0.9 ↑1.7 MB");
        assert_eq!(t(1), "↓922 KB");
        assert_eq!(t(2), "↑1.7 MB");
        assert_eq!(t(3), "↓115 Kb/s");
        assert_eq!(t(4), "↓14 KB/s");
        assert_eq!(t(5), "↓115 ↑49 Kb/s");
        assert_eq!(t(6), "↓14 ↑6 KB/s");
        assert_eq!(tampil(4, 0, 2048, 1000, 0, 0), "↑2 KB/s");
        assert_eq!(tampil(6, 1_887_437, 25 * 1024, 1000, 0, 0), "↓1.8 ↑0.0 MB/s");
        assert_eq!(tampil(6, -1, 0, 0, 0, 0), "↓0 ↑0 KB/s");
    }
}
