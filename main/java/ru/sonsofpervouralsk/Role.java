package ru.sonsofpervouralsk;

/** Четыре роли мода. */
public enum Role {
    IVAN(0, "Иван", "Истопник", "Топит печь, собирает угольки. К жаре устойчив: -10%."),
    KRANCH(1, "Кранч", "Бармен", "Шейкер: 3 предмета -> напиток. К жаре уязвим: +10%."),
    GOSHAN(2, "Гошан", "Снабженец", "Раз в 2 мин: 2 сигареты и 2 чипсов. Играет на гитаре."),
    EGASH(3, "Егаш", "Поэт", "Стих раз в 5 мин: жара в норму. Играет на гитаре.");

    public final int id;
    public final String title;
    public final String profession;
    public final String blurb;

    Role(int id, String title, String profession, String blurb) {
        this.id = id;
        this.title = title;
        this.profession = profession;
        this.blurb = blurb;
    }

    public static Role byId(int id) {
        for (Role r : values()) {
            if (r.id == id) return r;
        }
        return null;
    }
}
