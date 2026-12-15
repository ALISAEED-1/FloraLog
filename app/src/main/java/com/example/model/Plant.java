package com.example.model;

/**
 * Represents a plant tracked in the user's personal conservatory (SQLite-backed).
 */
public class Plant {
    private long id;
    private String name;
    private String species;
    private String location;
    private String sunlight;
    private int wateringDays;
    private int lastWateredDaysAgo;
    private String notes;
    private boolean favorite;

    public Plant(
            long id,
            String name,
            String species,
            String location,
            String sunlight,
            int wateringDays,
            int lastWateredDaysAgo,
            String notes,
            boolean favorite
    ) {
        this.id = id;
        this.name = name;
        this.species = species;
        this.location = location;
        this.sunlight = sunlight;
        this.wateringDays = wateringDays;
        this.lastWateredDaysAgo = lastWateredDaysAgo;
        this.notes = notes;
        this.favorite = favorite;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSpecies() {
        return species;
    }

    public void setSpecies(String species) {
        this.species = species;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getSunlight() {
        return sunlight;
    }

    public void setSunlight(String sunlight) {
        this.sunlight = sunlight;
    }

    public int getWateringDays() {
        return wateringDays;
    }

    public void setWateringDays(int wateringDays) {
        this.wateringDays = wateringDays;
    }

    public int getLastWateredDaysAgo() {
        return lastWateredDaysAgo;
    }

    public void setLastWateredDaysAgo(int lastWateredDaysAgo) {
        this.lastWateredDaysAgo = lastWateredDaysAgo;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean isFavorite() {
        return favorite;
    }

    public void setFavorite(boolean favorite) {
        this.favorite = favorite;
    }

    public int getDaysRemaining() {
        return wateringDays - lastWateredDaysAgo;
    }

    public boolean needsWater() {
        return getDaysRemaining() <= 0;
    }
}
