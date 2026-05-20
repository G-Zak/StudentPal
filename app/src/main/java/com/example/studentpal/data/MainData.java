package com.example.studentpal.data;

import com.example.studentpal.domain.OngoingCourse;

import java.util.ArrayList;
import java.util.List;

public class MainData {

    public List<OngoingCourse> getItems() {
        List<OngoingCourse> items = new ArrayList<>();
        items.add(new OngoingCourse("Java", "June 12, 2024", 50, "ongoing1"));
        items.add(new OngoingCourse("Flutter", "June 26, 2024", 60, "ongoing2"));
        items.add(new OngoingCourse("Italian", "July 22, 2024", 25, "ongoing3"));
        items.add(new OngoingCourse("Kotlin", "March 28, 2024", 80, "ongoing4"));
        return items;
    }
}
