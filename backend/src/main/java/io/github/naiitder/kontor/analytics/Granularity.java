package io.github.naiitder.kontor.analytics;

public enum Granularity {
    DAY("day"),
    MONTH("month");

    private final String sqlUnit;

    Granularity(String sqlUnit){
        this.sqlUnit = sqlUnit;
    }

    String sqlUnit(){
        return sqlUnit;
    }
}
