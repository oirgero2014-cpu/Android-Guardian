package org.androidguardian.app;

import java.util.Locale;

/** The new navigation is localized independently of legacy Portuguese diagnostics. */
final class GuardianCopy {
    enum Lang {
        PT("Português (Brasil)"), EN("English"), ES("Español");
        final String display;
        Lang(String display){this.display=display;}
        static Lang from(String value){
            if(value!=null)try{return valueOf(value);}catch(IllegalArgumentException ignored){}
            String system=Locale.getDefault().getLanguage();
            return "es".equals(system)?ES:"en".equals(system)?EN:PT;
        }
        String t(String pt,String en,String es){return this==EN?en:this==ES?es:pt;}
    }
    private GuardianCopy(){}
}
