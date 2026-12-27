package org.nekograph.feature.files;

import org.nekograph.feature.links.KnownNames;
import org.telegram.messenger.R;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** App files, and the traps in their names: photo.jpg.apk, gifts and fines, a name that is only "photo". */
public final class AppName {

    static final String PACKAGE = "application/vnd.android.package-archive";

    /** Android's own, and the bundles of several parts that app shops make. */
    private static final Set<String> ENDINGS = KnownNames.set("apk apks xapk apkm");

    /** The ending of a picture, a film, a song or a document, or signs that turn the reading direction. */
    private static final Pattern DOUBLE = Pattern.compile("\\.(jpe?g|png|gif|webp|hei[cf]|bmp|tiff?|mp4|m4v|mov|avi|mkv|3gp|webm|mpe?g|mp3|ogg|oga|opus|wav|m4a|aac|flac"
            + "|pdf|docx?|xlsx?|pptx?|txt|rtf|csv|zip|rar|7z)[\\s._-]*$|[\\u202a-\\u202e\\u2066-\\u2069]", Pattern.CASE_INSENSITIVE);
    /** Beginnings of words, for they get endings: gifts, prizes, fines, summons, rulings, parcels, invitations, congratulations. */
    private static final Pattern LURE = Pattern.compile(KnownNames.LURE + "|" + KnownNames.LURE_TOO
            + "|совға|совга|туҳфа|тухфа|ютуқ|ютуғ|ютук|аксия|акци[яи]|жарима|штраф|қарздор|чақирув|повестк|қарор(?!г)|постановл|посылк|таклифнома|табри[кг]|открытк|подар|приглашен|розыгрыш|выигр|лотере");
    /** What people send as a picture or a document; rasmiy is another word: official. Foto and video stand alone or with an Uzbek ending: Fotor is an app. */
    private static final Pattern MEDIA = Pattern.compile("rasm(?!iy)|surat|fotosurat|hujjat|to'y|расм(?!ий)|сурат|фотосурат|ҳужжат|хужжат|документ|тўй"
            + "|(?:foto|video|vidyo|vidio)(?:lar)?(?:imiz|ingiz|im|ing|miz|ngiz|m|ng|si|i)?(?:dagi|dan|da|ni|ning|ga|niki)?$|(?:фото|видео)(?:лар)?(?:имиз|ингиз|им|инг|миз|нгиз|м|нг|си|и)?(?:даги|дан|да|ни|нинг|га|ники)?$");
    private static final Set<String> MEDIA_WORDS = KnownNames.set("photo photos fotka fotki pic pics picture pictures image images img dcim dsc screenshot screenshots skrinshot selfie"
            + " videos vid pdf document documents dokument invoice receipt kvitansiya gift gifts bonus prize prizes priz premium"
            + " фотка фотки фотография фотографии картинка картинки изображение скриншот видос квитанция приз призы бонус");
    /** Say something only when nothing else stands there: "Files" can be an app as well. */
    private static final Set<String> WEAK_WORDS = KnownNames.set("toy toyi toyga toyimiz chek file files fayl fayllar doc docs docx scan skan card audio music musiqa album albom kino film clip klip invite invitation wedding svadba resume rezyume cv"
            + " чек файл файлы скан аудио музыка альбом кино фильм клип свадьба резюме");
    /** Do not make an app out of a photo: "this is your photo". */
    private static final Set<String> FILLERS = KnownNames.set("my our your you me is this the new full hd final copy from and wa jpg jpeg png mp apk uz ru en"
            + " mening bizning sizning meni bizni sizni siz sen bu shu ushbu va yangi eski barcha hamma nusxa мои мой моя наши твои твой ваши ваше ты вы это все новый новое новые");

    private AppName() {
    }

    public static boolean isApp(String name, String mime) {
        final int dot = name == null ? -1 : name.lastIndexOf('.');
        return PACKAGE.equals(mime) || dot >= 0 && ENDINGS.contains(name.substring(dot + 1).trim().toLowerCase(Locale.ROOT));
    }

    /** @return what is wrong with the name of an app file, or 0 */
    static int trap(String name) {
        if (name == null) return 0;
        final String base = name.substring(0, Math.max(0, name.lastIndexOf('.')));
        if (DOUBLE.matcher(base).find()) return R.string.NekoAppNameDouble;
        boolean media = false, weak = false, other = false;
        for (String word : KnownNames.words(base)) {
            if (LURE.matcher(word).lookingAt()) return R.string.NekoAppNameLure;
            if (MEDIA_WORDS.contains(word) || MEDIA.matcher(word).lookingAt()) media = true;
            else if (WEAK_WORDS.contains(word)) weak = true;
            else if (word.length() > 1 && !FILLERS.contains(word)) other = true;
        }
        if (media && !other) return R.string.NekoAppNameLure;
        return media || weak && !other ? R.string.NekoAppNameMedia : 0;
    }
}
