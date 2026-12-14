package org.androidguardian.app;

import java.util.Locale;

/** Localized navigation; legacy diagnostics and safety instructions remain in Portuguese. */
final class GuardianCopy {
    private static final String[] KEYS={
        "Início","Acesso","Apps","Proteção","Pesquisa","Idioma","Tema","Cancelar","Fechar",
        "Vidro verde escuro","Preto","Branco translúcido","Aparência da tela principal",
        "Idioma da navegação (tradução inicial)","Pesquisar função ou aplicativo",
        "Buscar no catálogo de aplicativos","Pesquisa Guardian","Entrar no Guardian   ›","CENTRAL DE MÓDULOS"
    };
    enum Lang {
        PT("Português (Brasil)","pt-BR",""),
        PTPT("Português (Portugal)","pt-PT","Início|Acesso|Apps|Proteção|Pesquisa|Idioma|Tema|Cancelar|Fechar|Vidro verde escuro|Preto|Branco translúcido|Aspeto do ecrã principal|Idioma da navegação (tradução inicial)|Pesquisar função ou aplicação|Pesquisar aplicações instaladas|Pesquisa Guardian|Entrar no Guardian   ›|PAINEL DE MÓDULOS"),
        EN("English","en",""),
        ES("Español (España)","es-ES",""),
        ES419("Español (Latinoamérica)","es-419","Inicio|Acceso|Apps|Protección|Buscar|Idioma|Tema|Cancelar|Cerrar|Vidrio verde oscuro|Negro|Vidrio claro|Apariencia de la pantalla principal|Idioma de navegación (traducción inicial)|Buscar función o aplicación|Buscar aplicaciones instaladas|Búsqueda Guardian|Entrar en Guardian   ›|PANEL DE MÓDULOS"),
        FR("Français","fr","Accueil|Accès|Applis|Protection|Recherche|Langue|Thème|Annuler|Fermer|Verre vert foncé|Noir|Verre clair|Apparence de l’écran principal|Langue de navigation (traduction initiale)|Rechercher une fonction ou une appli|Rechercher les applis installées|Recherche Guardian|Ouvrir Guardian   ›|TABLEAU DE BORD"),
        DE("Deutsch","de","Start|Zugriff|Apps|Schutz|Suche|Sprache|Design|Abbrechen|Schließen|Dunkelgrünes Glas|Schwarz|Helles Glas|Aussehen des Hauptbildschirms|Navigationssprache (erste Übersetzung)|Funktion oder App suchen|Installierte Apps suchen|Guardian-Suche|Guardian öffnen   ›|ÜBERSICHT"),
        IT("Italiano","it","Home|Accesso|App|Protezione|Cerca|Lingua|Tema|Annulla|Chiudi|Vetro verde scuro|Nero|Vetro chiaro|Aspetto della schermata principale|Lingua di navigazione (traduzione iniziale)|Cerca funzione o app|Cerca app installate|Ricerca Guardian|Apri Guardian   ›|PANNELLO MODULI"),
        RU("Русский","ru","Главная|Доступ|Прилож.|Защита|Поиск|Язык|Тема|Отмена|Закрыть|Тёмно-зелёное стекло|Чёрный|Светлое стекло|Вид главного экрана|Язык навигации (начальный перевод)|Поиск функции или приложения|Поиск установленных приложений|Поиск Guardian|Открыть Guardian   ›|ПАНЕЛЬ МОДУЛЕЙ"),
        ZH("简体中文","zh-Hans","首页|访问|应用|保护|搜索|语言|主题|取消|关闭|深绿色玻璃|黑色|浅色玻璃|主屏幕外观|导航语言（初步翻译）|搜索功能或应用|搜索已安装的应用|Guardian 搜索|打开 Guardian   ›|功能面板"),
        JA("日本語","ja","ホーム|アクセス|アプリ|保護|検索|言語|テーマ|キャンセル|閉じる|深緑のガラス調|黒|明るいガラス調|メイン画面の外観|ナビゲーション言語（初期翻訳）|機能・アプリを検索|インストール済みアプリを検索|Guardian 検索|Guardian を開く   ›|機能一覧"),
        KO("한국어","ko","홈|접근|앱|보호|검색|언어|테마|취소|닫기|진한 녹색 유리|검정|밝은 유리|메인 화면 외관|탐색 언어 (초기 번역)|기능 또는 앱 검색|설치된 앱 검색|Guardian 검색|Guardian 열기   ›|기능 패널"),
        HI("हिन्दी","hi","होम|पहुँच|ऐप्स|सुरक्षा|खोज|भाषा|थीम|रद्द करें|बंद करें|गहरा हरा काँच|काला|हल्का काँच|मुख्य स्क्रीन का रूप|नेविगेशन भाषा (प्रारंभिक अनुवाद)|फ़ीचर या ऐप खोजें|इंस्टॉल किए गए ऐप खोजें|Guardian खोज|Guardian खोलें   ›|मॉड्यूल पैनल"),
        AR("العربية","ar","الرئيسية|الوصول|التطبيقات|الحماية|بحث|اللغة|المظهر|إلغاء|إغلاق|زجاج أخضر داكن|أسود|زجاج فاتح|مظهر الشاشة الرئيسية|لغة التنقل (ترجمة أولية)|ابحث عن وظيفة أو تطبيق|ابحث عن التطبيقات المثبتة|بحث Guardian|افتح Guardian   ›|لوحة الوظائف"),
        ID("Bahasa Indonesia","id","Beranda|Akses|Aplikasi|Proteksi|Cari|Bahasa|Tema|Batal|Tutup|Kaca hijau gelap|Hitam|Kaca terang|Tampilan layar utama|Bahasa navigasi (terjemahan awal)|Cari fitur atau aplikasi|Cari aplikasi terpasang|Pencarian Guardian|Buka Guardian   ›|PANEL MODUL"),
        TR("Türkçe","tr","Ana sayfa|Erişim|Uygulama|Koruma|Ara|Dil|Tema|İptal|Kapat|Koyu yeşil cam|Siyah|Açık cam|Ana ekran görünümü|Gezinme dili (ilk çeviri)|İşlev veya uygulama ara|Yüklü uygulamaları ara|Guardian araması|Guardian'ı aç   ›|MODÜL PANELİ"),
        VI("Tiếng Việt","vi","Trang chủ|Truy cập|Ứng dụng|Bảo vệ|Tìm kiếm|Ngôn ngữ|Giao diện|Hủy|Đóng|Kính xanh đậm|Đen|Kính sáng|Giao diện màn hình chính|Ngôn ngữ điều hướng (bản dịch ban đầu)|Tìm chức năng hoặc ứng dụng|Tìm ứng dụng đã cài đặt|Tìm kiếm Guardian|Mở Guardian   ›|BẢNG CHỨC NĂNG"),
        TH("ไทย","th","หน้าหลัก|การเข้าถึง|แอป|การป้องกัน|ค้นหา|ภาษา|ธีม|ยกเลิก|ปิด|กระจกสีเขียวเข้ม|สีดำ|กระจกสีอ่อน|รูปลักษณ์หน้าจอหลัก|ภาษาการนำทาง (คำแปลเบื้องต้น)|ค้นหาฟังก์ชันหรือแอป|ค้นหาแอปที่ติดตั้ง|ค้นหา Guardian|เปิด Guardian   ›|แผงฟังก์ชัน"),
        PL("Polski","pl","Start|Dostęp|Aplikacje|Ochrona|Szukaj|Język|Motyw|Anuluj|Zamknij|Ciemnozielone szkło|Czarny|Jasne szkło|Wygląd ekranu głównego|Język nawigacji (wstępne tłumaczenie)|Szukaj funkcji lub aplikacji|Szukaj zainstalowanych aplikacji|Wyszukiwanie Guardian|Otwórz Guardian   ›|PANEL MODUŁÓW"),
        UK("Українська","uk","Головна|Доступ|Застосунки|Захист|Пошук|Мова|Тема|Скасувати|Закрити|Темно-зелене скло|Чорний|Світле скло|Вигляд головного екрана|Мова навігації (початковий переклад)|Пошук функції або застосунку|Пошук установлених застосунків|Пошук Guardian|Відкрити Guardian   ›|ПАНЕЛЬ МОДУЛІВ");
        final String display,tag;
        private final String[] translations;
        Lang(String display,String tag,String values){this.display=display;this.tag=tag;this.translations=values.isEmpty()?new String[0]:values.split("\\|",-1);}
        static Lang from(String value){
            if(value!=null)try{return valueOf(value);}catch(IllegalArgumentException ignored){}
            return forLocale(Locale.getDefault());
        }
        static Lang forLocale(Locale locale){
            String lang=locale.getLanguage(), country=locale.getCountry();
            if("pt".equals(lang))return "PT".equals(country)?PTPT:PT;
            if("es".equals(lang))return country.isEmpty()||"ES".equals(country)?ES:ES419;
            for(Lang item:values())if(Locale.forLanguageTag(item.tag).getLanguage().equals(lang))return item;
            return PT;
        }
        String t(String pt,String en,String es){
            if(this==EN)return en;
            if(this==ES)return es;
            if(this==PT)return pt;
            for(int i=0;i<KEYS.length;i++)if(KEYS[i].equals(pt)&&i<translations.length&&!translations[i].isEmpty())return translations[i];
            return this==PTPT?pt:this==ES419?es:en;
        }
        String flag(){
            switch(this){
                case PT:return "🇧🇷";case PTPT:return "🇵🇹";case EN:return "🇺🇸 🇬🇧";
                case ES:return "🇪🇸";case ES419:return "🇦🇷 🇨🇱 🇵🇾 🇺🇾";
                case FR:return "🇫🇷";case DE:return "🇩🇪";case IT:return "🇮🇹";
                case RU:return "🇷🇺";case ZH:return "🇨🇳";case JA:return "🇯🇵";
                case KO:return "🇰🇷";case HI:return "🇮🇳";case AR:return "🇸🇦";
                case ID:return "🇮🇩";case TR:return "🇹🇷";case VI:return "🇻🇳";
                case TH:return "🇹🇭";case PL:return "🇵🇱";case UK:return "🇺🇦";
                default:return "🌐";
            }
        }
        String cleaner(){
            switch(this){
                case PT:case PTPT:return "Limpeza";case ES:case ES419:return "Limpieza";
                case FR:return "Nettoyer";case DE:return "Reinigen";case IT:return "Pulizia";
                case RU:return "Очистка";case ZH:return "清理";case JA:return "整理";case KO:return "정리";
                case HI:return "सफाई";case AR:return "تنظيف";case ID:return "Bersih";case TR:return "Temizle";
                case VI:return "Dọn dẹp";case TH:return "ล้าง";case PL:return "Czyszczenie";case UK:return "Очищення";
                default:return "Cleaner";
            }
        }
        boolean completeNavigation(){return this==PT||this==EN||this==ES||translations.length==KEYS.length;}
    }
    private GuardianCopy(){}
}
