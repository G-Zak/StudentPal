package com.example.studentpal.domain.ViewModel;

import androidx.lifecycle.ViewModel;

import com.example.studentpal.data.MainData;
import com.example.studentpal.domain.OngoingCourse;

import java.util.List;

public class FragmentHomeViewModel extends ViewModel {
    private MainData mainData;
    public FragmentHomeViewModel(){
        this.mainData = new MainData();
    }

    public List<OngoingCourse> loadData(){
        mainData.getItems();
        return null;
    }
}
