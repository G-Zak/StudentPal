package com.example.studentpal.domain.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.studentpal.presenter.fragments.NotesFragment;
import com.example.studentpal.presenter.fragments.EventsFragment;
import com.example.studentpal.presenter.fragments.Add_Fragment;
import com.example.studentpal.presenter.fragments.LocalAiChatFragment;
import com.example.studentpal.presenter.fragments.Profile_Fragment;

public class AdapterViewPager extends FragmentStateAdapter {

    public AdapterViewPager(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return new NotesFragment();
            case 1:
                return new EventsFragment();
            case 2:
                return new Add_Fragment();
            case 3:
                return new LocalAiChatFragment();
            case 4:
            default:
                return new Profile_Fragment();
        }
    }

    @Override
    public int getItemCount() {
        return 5;
    }
}
