package com.example.carlog;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class CarLogoResolver {

    private static final String TAG = "CarLogoResolver";
    private static final String PREFS = "carlog_prefs";
    private static final String KEY_THUMBS_EXTRACTED_V1 = "thumbs_extracted_v1";

    private static final Map<String, String> CONTAINS_TO_SLUG = new HashMap<>();
    static {
        CONTAINS_TO_SLUG.put("טויוטה", "toyota");
        CONTAINS_TO_SLUG.put("קיה", "kia");
        CONTAINS_TO_SLUG.put("פורשה", "porsche");
        CONTAINS_TO_SLUG.put("פורד", "ford");
        CONTAINS_TO_SLUG.put("ניסאן", "nissan");
        CONTAINS_TO_SLUG.put("רנו", "renault");
        CONTAINS_TO_SLUG.put("יונדאי", "hyundai");
        CONTAINS_TO_SLUG.put("קרייזלר", "chrysler");
        CONTAINS_TO_SLUG.put("פיאט", "fiat");
        CONTAINS_TO_SLUG.put("מרצדס", "mercedes-benz");
        CONTAINS_TO_SLUG.put("מרצדס בנץ", "mercedes-benz");
        CONTAINS_TO_SLUG.put("אלפא", "alfa-romeo");
        CONTAINS_TO_SLUG.put("אלפא רומיאו", "alfa-romeo");
        CONTAINS_TO_SLUG.put("סוזוקי", "suzuki");
        CONTAINS_TO_SLUG.put("אאודי", "audi");
        CONTAINS_TO_SLUG.put("ב מ וו", "bmw");
        CONTAINS_TO_SLUG.put("ב.מ.וו", "bmw");
        CONTAINS_TO_SLUG.put("במוו", "bmw");
        CONTAINS_TO_SLUG.put("פולקסווגן", "volkswagen");
        CONTAINS_TO_SLUG.put("פולקס וואגן", "volkswagen");
        CONTAINS_TO_SLUG.put("סקודה", "skoda");
        CONTAINS_TO_SLUG.put("סיאט", "seat");
        CONTAINS_TO_SLUG.put("קופרה", "cupra");
        CONTAINS_TO_SLUG.put("פיג'ו", "peugeot");
        CONTAINS_TO_SLUG.put("פיגו", "peugeot");
        CONTAINS_TO_SLUG.put("סיטרואן", "citroen");
        CONTAINS_TO_SLUG.put("אופל", "opel");
        CONTAINS_TO_SLUG.put("שברולט", "chevrolet");
        CONTAINS_TO_SLUG.put("שברולט-דייהו", "chevrolet");
        CONTAINS_TO_SLUG.put("מאזדה", "mazda");
        CONTAINS_TO_SLUG.put("מיצובישי", "mitsubishi");
        CONTAINS_TO_SLUG.put("סובארו", "subaru");
        CONTAINS_TO_SLUG.put("הונדה", "honda");
        CONTAINS_TO_SLUG.put("טסלה", "tesla");
        CONTAINS_TO_SLUG.put("וולבו", "volvo");
        CONTAINS_TO_SLUG.put("לקסוס", "lexus");
        CONTAINS_TO_SLUG.put("דאציה", "dacia");
        CONTAINS_TO_SLUG.put("פולסטאר", "polestar");
        CONTAINS_TO_SLUG.put("מיני", "mini");
        CONTAINS_TO_SLUG.put("לינקולן", "lincoln");
        CONTAINS_TO_SLUG.put("ג'יפ", "jeep");
        CONTAINS_TO_SLUG.put("גיפ", "jeep");
        CONTAINS_TO_SLUG.put("דודג'", "dodge");
        CONTAINS_TO_SLUG.put("דודג", "dodge");
        CONTAINS_TO_SLUG.put("פיאט קרייזלר", "fiat");
        CONTAINS_TO_SLUG.put("פיאט-קרייזלר", "fiat");
        CONTAINS_TO_SLUG.put("לנצ'יה", "lancia");
        CONTAINS_TO_SLUG.put("לנצייה", "lancia");
        CONTAINS_TO_SLUG.put("אלפין", "alpine");
        CONTAINS_TO_SLUG.put("די אס", "ds");
        CONTAINS_TO_SLUG.put("די.אס", "ds");
        CONTAINS_TO_SLUG.put("יגואר", "jaguar");
        CONTAINS_TO_SLUG.put("לנדרובר", "land-rover");
        CONTAINS_TO_SLUG.put("לנד רובר", "land-rover");
        CONTAINS_TO_SLUG.put("בנטלי", "bentley");
        CONTAINS_TO_SLUG.put("רולס", "rolls-royce");
        CONTAINS_TO_SLUG.put("רולס רויס", "rolls-royce");
        CONTAINS_TO_SLUG.put("רולס-רויס", "rolls-royce");
        CONTAINS_TO_SLUG.put("פרארי", "ferrari");
        CONTAINS_TO_SLUG.put("למבורגיני", "lamborghini");
        CONTAINS_TO_SLUG.put("מזארטי", "maserati");
        CONTAINS_TO_SLUG.put("אסטון מרטין", "aston-martin");
        CONTAINS_TO_SLUG.put("מקאלרן", "mclaren");
        CONTAINS_TO_SLUG.put("מקלארין", "mclaren");
        CONTAINS_TO_SLUG.put("לוטוס", "lotus");
        CONTAINS_TO_SLUG.put("מורגן", "morgan");
        CONTAINS_TO_SLUG.put("קאדילאק", "cadillac");
        CONTAINS_TO_SLUG.put("ביואיק", "buick");
        CONTAINS_TO_SLUG.put("האמר", "hummer");
        CONTAINS_TO_SLUG.put("איסוזו", "isuzu");
        CONTAINS_TO_SLUG.put("צ'רי", "chery");
        CONTAINS_TO_SLUG.put("צ׳רי", "chery");
        CONTAINS_TO_SLUG.put("ג'ילי", "geely");
        CONTAINS_TO_SLUG.put("גילי", "geely");
        CONTAINS_TO_SLUG.put("בי ווי די", "byd");
        CONTAINS_TO_SLUG.put("בי.ווי.די", "byd");
        CONTAINS_TO_SLUG.put("BYD", "byd");
        CONTAINS_TO_SLUG.put("מ.ג", "mg");
        CONTAINS_TO_SLUG.put("MG", "mg");
        CONTAINS_TO_SLUG.put("זיקר", "zeekr");
        CONTAINS_TO_SLUG.put("אקספנג", "xpeng");
        CONTAINS_TO_SLUG.put("דונגפנג", "dongfeng");
        CONTAINS_TO_SLUG.put("גרייט וול", "great-wall");
        CONTAINS_TO_SLUG.put("מקסוס", "maxus");
        CONTAINS_TO_SLUG.put("ליפמוטור", "leapmotor");
        CONTAINS_TO_SLUG.put("ניאו", "nio");
        CONTAINS_TO_SLUG.put("סקיוול", "skywell");
        CONTAINS_TO_SLUG.put("ג'.מ", "gm");
        CONTAINS_TO_SLUG.put("ג.מ", "gm");
        CONTAINS_TO_SLUG.put("GM", "gm");
        CONTAINS_TO_SLUG.put("ג'י.אמ.סי", "gmc");
        CONTAINS_TO_SLUG.put("GMC", "gmc");

        // CONTAINS_TO_SLUG.put("חברה בעברית", "english");
    }



    /** מקבל manufacturer ומחזיר File ללוגו מתוך thumb.zip */
    public static File getLogoFileForManufacturer(Context ctx, String manufacturerRaw) {
        if (ctx == null || manufacturerRaw == null) return null;

        String slug = toSlug(manufacturerRaw);
        if (slug == null) return null;

        ensureThumbsExtracted(ctx);

        // try <slug>.png
        File f = new File(ctx.getCacheDir(), "thumbs/" + slug + ".png");
        if (f.exists()) return f;

        // try underscore instead of -
        File alt = new File(ctx.getCacheDir(), "thumbs/" + slug.replace("-", "_") + ".png");
        if (alt.exists()) return alt;

        return null;
    }

    /* =======================
       slug logic
       ======================= */

    private static String toSlug(String manufacturerRaw) {
        String cleaned = normalize(manufacturerRaw);

        if (cleaned.matches("[a-z0-9]+([\\-_][a-z0-9]+)*")) {
            return cleaned.replace("_", "-");
        }

        for (Map.Entry<String, String> e : CONTAINS_TO_SLUG.entrySet()) {
            if (cleaned.contains(normalize(e.getKey()))) {
                return e.getValue();
            }
        }
        return null;
    }

    private static String normalize(String s) {
        if (s == null) return "";
        s = s.toLowerCase(Locale.ROOT);
        s = s.replaceAll("[\"'״׳]", " ");
        s = s.replaceAll("[\\p{Punct}]", " ");
        s = s.replaceAll("\\s+", " ").trim();
        return s;
    }

    /* =======================
       ZIP extraction
       ======================= */

    private static void ensureThumbsExtracted(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        boolean extracted = sp.getBoolean(KEY_THUMBS_EXTRACTED_V1, false);

        File outDir = new File(ctx.getCacheDir(), "thumbs");
        if (extracted && outDir.exists()) return;

        deleteDir(outDir);
        outDir.mkdirs();

        int count = 0;

        try (InputStream is = ctx.getResources().openRawResource(R.raw.thumb);
             ZipInputStream zis = new ZipInputStream(is)) {

            ZipEntry entry;
            byte[] buffer = new byte[32 * 1024];

            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;

                String name = entry.getName();
                String baseName = name.substring(name.lastIndexOf('/') + 1);

                File outFile = new File(outDir, baseName);

                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                    int len;
                    while ((len = zis.read(buffer)) > 0)
                    {
                        fos.write(buffer, 0, len);
                    }
                }
                count++;
                zis.closeEntry();
            }

            Log.d(TAG, "Extracted " + count + " logos");
            sp.edit().putBoolean(KEY_THUMBS_EXTRACTED_V1, true).apply();

        } catch (Exception e) {
            Log.e(TAG, "Extraction failed", e);
        }
    }

    private static void deleteDir(File dir) {
        if (dir == null || !dir.exists()) return;
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory()) deleteDir(f);
                else f.delete();
            }
        }
        dir.delete();
    }
}
