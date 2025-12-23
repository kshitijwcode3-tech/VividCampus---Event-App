package com.example.myapplication;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.StyleSpan;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {
    private List<EventModel> eventList;
    private Context context;
    private DatabaseReference databaseReference;
    private OnEventDeletedListener mListener;
    private boolean isNotification;
    private boolean isTeacher;
    private boolean isHistory;
    private final int EXPIRED_EVENT_COLOR = Color.parseColor("#E0E0E0"); // Define the expired event color

    public interface OnEventDeletedListener {
        void onEventDeleted();
    }

    public void setOnEventDeletedListener(OnEventDeletedListener listener) {
        mListener = listener;
    }

    public EventAdapter(Context context, List<EventModel> eventList, boolean isNotification, boolean isTeacher) {
        this.context = context;
        this.eventList = eventList;
        this.databaseReference = FirebaseDatabase.getInstance().getReference("events");
        this.isNotification = isNotification;
        this.isTeacher = isTeacher;
        this.isHistory = context instanceof HistoryActivity;
    }

    public EventAdapter(Context context, List<EventModel> eventList, boolean isTeacher) {
        this.context = context;
        this.eventList = eventList;
        this.databaseReference = FirebaseDatabase.getInstance().getReference("events");
        this.isNotification = false;
        this.isTeacher = isTeacher;
        this.isHistory = context instanceof HistoryActivity;
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        EventModel event = eventList.get(position);

        if ("No events scheduled for this date".equals(event.getTitle()) ||
                "No completed events found".equals(event.getTitle())) {
            String formattedDate = formatDate(event.getDate());
            holder.dateTextView.setText("📌 " + formattedDate + "\n");
            holder.titleTextView.setText(event.getTitle());
            holder.cardView.setCardBackgroundColor(Color.parseColor("#e7dddd"));

            holder.startTimeTextView.setVisibility(View.GONE);
            holder.endTimeTextView.setVisibility(View.GONE);
            holder.descriptionTextView.setVisibility(View.GONE);
            holder.menuImageView.setVisibility(View.GONE);
            holder.expiredIconImageView.setVisibility(View.GONE); // Hide expired icon for no events

            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) holder.titleTextView.getLayoutParams();
            params.bottomMargin = 60;
            holder.titleTextView.setLayoutParams(params);

            holder.cardView.setClickable(false);
        } else if (isHistory) {
            // Special handling for history items - show only date and title
            String formattedDate = formatDate(event.getDate());
            holder.dateTextView.setText("📌 " + formattedDate + "\n");
            holder.titleTextView.setText(makeBoldText("▶ Event Title", event.getTitle()));

            // Hide other views
            holder.startTimeTextView.setVisibility(View.GONE);
            holder.endTimeTextView.setVisibility(View.GONE);
            holder.descriptionTextView.setVisibility(View.GONE);
            holder.menuImageView.setVisibility(View.GONE);

            // Show the expired icon in HistoryActivity
            holder.expiredIconImageView.setVisibility(View.VISIBLE);

            // Set the background color for expired events in history
            holder.cardView.setCardBackgroundColor(EXPIRED_EVENT_COLOR);

            // Add bottom margin to title for better spacing
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) holder.titleTextView.getLayoutParams();
            params.bottomMargin = 60;
            holder.titleTextView.setLayoutParams(params);

            // Make card clickable to show details
            holder.cardView.setOnClickListener(v -> {
                Intent intent = new Intent(context, EventDetailsActivity.class);
                intent.putExtra("event", event);
                intent.putExtra("color", EXPIRED_EVENT_COLOR); // Pass the fixed color
                context.startActivity(intent);
            });
        } else {
            String formattedDate = formatDate(event.getDate());
            holder.dateTextView.setText("📌 " + formattedDate + "\n");

            holder.titleTextView.setText(makeBoldText("▶ Event Title", event.getTitle()));

            // Hide the expired icon in the main view
            holder.expiredIconImageView.setVisibility(View.GONE);

            if (isNotification) {
                holder.startTimeTextView.setVisibility(View.GONE);
                holder.endTimeTextView.setVisibility(View.GONE);
                holder.descriptionTextView.setVisibility(View.GONE);
                holder.menuImageView.setVisibility(View.GONE);

                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) holder.titleTextView.getLayoutParams();
                params.bottomMargin = 60;
                holder.titleTextView.setLayoutParams(params);
            } else {
                // Only show start and end time
                holder.startTimeTextView.setText(makeBoldText("▶ Start Time", event.getStartTime()));
                holder.endTimeTextView.setText(makeBoldText("▶ End Time", event.getEndTime()));

                holder.startTimeTextView.setVisibility(View.VISIBLE);
                holder.endTimeTextView.setVisibility(View.VISIBLE);
                holder.descriptionTextView.setVisibility(View.GONE); // Hide description

                if (isTeacher) { // Show menu only for teachers
                    holder.menuImageView.setVisibility(View.VISIBLE);
                } else {
                    holder.menuImageView.setVisibility(View.GONE);
                }

                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) holder.titleTextView.getLayoutParams();
                params.bottomMargin = 0;
                holder.titleTextView.setLayoutParams(params);
            }

            String eventKey = event.getDate() + "" + event.getTitle() + "" + event.getStartTime();
            int color = getSavedColor(eventKey);
            holder.cardView.setCardBackgroundColor(color);

            holder.cardView.setOnClickListener(v -> {
                Intent intent = new Intent(context, EventDetailsActivity.class);
                intent.putExtra("event", event); // Pass the entire event object
                intent.putExtra("color", color);
                context.startActivity(intent);
            });

            if (isTeacher && !isNotification) { // Show menu only for teachers
                holder.menuImageView.setOnClickListener(v -> showCustomPopupMenu(holder.menuImageView, event));
                holder.cardView.setClickable(true);
            } else {
                holder.cardView.setClickable(true);
            }
        }
    }

    @Override
    public int getItemCount() {
        return eventList.size();
    }

    private void showCustomPopupMenu(View anchorView, EventModel event) {
        LayoutInflater inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        View popupView = inflater.inflate(R.layout.custom_popup_menu, null);

        PopupWindow popupWindow = new PopupWindow(popupView, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popupWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        TextView editTextView = popupView.findViewById(R.id.menu_edit);
        TextView deleteTextView = popupView.findViewById(R.id.menu_delete);

        popupView.setScaleX(0.5f);
        popupView.setScaleY(0.5f);
        popupView.animate().scaleX(1f).scaleY(1f).setDuration(200).start();

        editTextView.setOnClickListener(v -> {
            popupWindow.dismiss();
            openEventFormForEdit(event);
        });

        deleteTextView.setOnClickListener(v -> {
            popupWindow.dismiss();
            // Show confirmation dialog instead of directly deleting the event
            showDeleteConfirmationDialog(event);
        });

        popupWindow.showAsDropDown(anchorView, -120, 0);
    }

    private void showDeleteConfirmationDialog(EventModel event) {
        // Create a dialog using AlertDialog or a custom dialog
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(context);

        // Inflate the custom layout for the dialog
        View confirmView = LayoutInflater.from(context).inflate(R.layout.delete_confirmation_dialog, null);
        builder.setView(confirmView);

        // Create and show the dialog
        final android.app.AlertDialog dialog = builder.create();
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();

        Animation zoomInAnimation = AnimationUtils.loadAnimation(context, R.anim.zoom_in_animation);
        confirmView.startAnimation(zoomInAnimation);

        // Get references to the Yes and No buttons
        TextView yesButton = confirmView.findViewById(R.id.btnConfirm);
        TextView noButton = confirmView.findViewById(R.id.btnCancel);

        // Set click listeners
        yesButton.setOnClickListener(v -> {
            dialog.dismiss();
            deleteEvent(event);  // Call the existing delete method
        });

        noButton.setOnClickListener(v -> dialog.dismiss());
    }

    private void openEventFormForEdit(EventModel event) {
        try {
            Intent intent = new Intent(context, EventForm.class);
            intent.putExtra("date", event.getDate());
            intent.putExtra("event", event);
            intent.putExtra("key", event.getKey());
            context.startActivity(intent);
        } catch (Exception e) {
            Log.e("EventAdapter", "Error opening event form: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void deleteEvent(EventModel event) {
        int position = eventList.indexOf(event);
        if (position != -1) {
            databaseReference.child(event.getDate()).child(event.getKey()).removeValue()
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(context, "Event deleted successfully", Toast.LENGTH_SHORT).show();
                        eventList.remove(position);
                        notifyItemRemoved(position);
                        if (mListener != null) {
                            mListener.onEventDeleted();
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(context, "Error deleting event: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        }
    }

    private int getSavedColor(String eventKey) {
        SharedPreferences prefs = context.getSharedPreferences("EventColors", Context.MODE_PRIVATE);

        if (prefs.contains(eventKey)) {
            return prefs.getInt(eventKey, Color.WHITE);
        } else{
            int newColor = getColorForEvent(eventKey);
            prefs.edit().putInt(eventKey, newColor).apply();
            return newColor;
        }
    }

    private int getColorForEvent(String eventKey) {
        int hash = eventKey.hashCode();
        Random random = new Random(hash);

        int red = 180 + random.nextInt(76);
        int green = 180 + random.nextInt(76);
        int blue = 180 + random.nextInt(76);
        return Color.rgb(red, green, blue);
    }

    private String formatDate(String dateStr) {
        if (dateStr == null) {
            return "Unknown Date";
        }

        SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat outputFormat = new SimpleDateFormat("EEEE, MMMM dd,yyyy", Locale.getDefault());
        try {
            Date date = inputFormat.parse(dateStr);
            return outputFormat.format(date);
        } catch (ParseException e) {
            e.printStackTrace();
            return dateStr;
        }
    }

    private SpannableString makeBoldText(String label, String value) {
        if (value == null) {
            value = "";
        }
        String text = label + " : " + value;
        SpannableString spannableString = new SpannableString(text);
        spannableString.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, label.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        return spannableString;
    }

    public static class EventViewHolder extends RecyclerView.ViewHolder {
        TextView titleTextView, startTimeTextView, endTimeTextView, descriptionTextView, dateTextView;
        CardView cardView;
        ImageView menuImageView;
        ImageView expiredIconImageView; // Add this

        public EventViewHolder(View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.card_view);
            titleTextView = itemView.findViewById(R.id.event_title);
            startTimeTextView = itemView.findViewById(R.id.event_start_time);
            endTimeTextView = itemView.findViewById(R.id.event_end_time);
            descriptionTextView = itemView.findViewById(R.id.event_description);
            dateTextView = itemView.findViewById(R.id.event_date);
            menuImageView = itemView.findViewById(R.id.event_menu_image);
            expiredIconImageView = itemView.findViewById(R.id.expired_icon); // Initialize this
        }
    }
}