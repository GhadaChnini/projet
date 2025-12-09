package com.example.project;

public class PlaceDetail {
    private String name;
    private String type;
    private String fullDistance;

    public PlaceDetail(String name, String type, String fullDistance) {
        this.name = name;
        this.type = type;
        this.fullDistance = fullDistance;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getFullDistance() { return fullDistance; }
    public void setFullDistance(String fullDistance) { this.fullDistance = fullDistance; }

    @Override
    public String toString() {
        return "PlaceDetail{" +
                "name='" + name + '\'' +
                ", type='" + type + '\'' +
                ", fullDistance='" + fullDistance + '\'' +
                '}';
    }
}
