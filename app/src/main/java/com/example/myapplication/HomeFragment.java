package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.cardview.widget.CardView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class HomeFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        // Find the CardViews
        CardView academicEventsCard = view.findViewById(R.id.academic_events_card);
        CardView environmentalEventsCard = view.findViewById(R.id.environmental_events_card);
        CardView culturalEventsCard = view.findViewById(R.id.cultural_events_card);
        CardView sportsEventsCard = view.findViewById(R.id.sports_events_card);
        CardView technicalEventsCard = view.findViewById(R.id.technical_events_card);
        CardView socialEventsCard = view.findViewById(R.id.social_events_card); // Add this line

        // Set OnClickListener for Academic Events
        academicEventsCard.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), AcademicEventsActivity.class);
            startActivity(intent);
        });

        // Set OnClickListener for Environmental Events
        environmentalEventsCard.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), EnvironmentalEventsActivity.class);
            startActivity(intent);
        });

        // Set OnClickListener for Cultural Events
        culturalEventsCard.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), CulturalEventsActivity.class);
            startActivity(intent);
        });

        // Set OnClickListener for Sports Events
        sportsEventsCard.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), SportsEventsActivity.class);
            startActivity(intent);
        });

        // Set OnClickListener for Technical Events
        technicalEventsCard.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), TechnicalEventsActivity.class);
            startActivity(intent);
        });

        // Set OnClickListener for Social Events
        socialEventsCard.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), SocialEventsActivity.class); // Make sure you have this activity
            startActivity(intent);
        });

        return view;
    }
}