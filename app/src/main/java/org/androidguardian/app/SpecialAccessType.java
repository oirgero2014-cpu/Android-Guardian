package org.androidguardian.app;

/** Categories explicitly configured by the user, independent of accessibility selection. */
enum SpecialAccessType {
    NOTIFICATION("Leitores de notificações","notifications",305),
    ADMIN("Administradores do dispositivo","administrators",306);
    final String title,key;
    final int notificationId;
    SpecialAccessType(String title,String key,int id){this.title=title;this.key=key;notificationId=id;}
    static SpecialAccessType from(String value){
        for(SpecialAccessType type:values())if(type.key.equals(value))return type;
        return NOTIFICATION;
    }
}
