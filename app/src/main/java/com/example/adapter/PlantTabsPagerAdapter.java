package com.example.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.fragment.PlantListFragment;

/**
 * Assignment 3 - Tab Navigation FragmentStateAdapter:
 * Supplies three filtered plant views (All, Needs Water, Favorites) for ViewPager2.
 */
public class PlantTabsPagerAdapter extends FragmentStateAdapter {

    public static final int TAB_ALL = 0;
    public static final int TAB_NEEDS_WATER = 1;
    public static final int TAB_FAVORITES = 2;

    public PlantTabsPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        return PlantListFragment.newInstance(position);
    }

    @Override
    public int getItemCount() {
        return 3;
    }
}
