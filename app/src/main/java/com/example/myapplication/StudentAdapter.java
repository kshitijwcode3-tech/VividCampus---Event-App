package com.example.myapplication;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.StudentViewHolder> {

    private List<UserModel> studentList;
    private List<UserModel> selectedStudents = new ArrayList<>();
    private final int selectedColor = Color.parseColor("#81C784");
    private final int defaultColor = Color.WHITE;
    private OnStudentSelectedListener listener;

    public StudentAdapter(List<UserModel> studentList) {
        this.studentList = studentList;
    }

    public void setOnStudentSelectedListener(OnStudentSelectedListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public StudentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.student_list_item, parent, false);
        return new StudentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StudentViewHolder holder, int position) {
        UserModel student = studentList.get(position);
        holder.nameTextView.setText(student.getFirstName() + " " + student.getLastName());
        holder.enrollmentTextView.setText(student.getEnrollmentNumber());

        holder.nameTextView.setTextColor(Color.BLACK);
        holder.nameTextView.setTypeface(null, android.graphics.Typeface.BOLD);
        holder.enrollmentTextView.setTextColor(Color.BLACK);

        if (selectedStudents.contains(student)) {
            holder.cardView.setCardBackgroundColor(selectedColor);
        } else {
            holder.cardView.setCardBackgroundColor(defaultColor);
        }

        holder.itemView.setOnClickListener(v -> {
            if (selectedStudents.contains(student)) {
                selectedStudents.remove(student);
                holder.cardView.setCardBackgroundColor(defaultColor);
            } else {
                selectedStudents.add(student);
                holder.cardView.setCardBackgroundColor(selectedColor);
            }
            if (listener != null) {
                listener.onStudentSelected(selectedStudents.size());
            }
        });
    }

    @Override
    public int getItemCount() {
        return studentList.size();
    }

    public void updateList(List<UserModel> newList) {
        studentList = new ArrayList<>(newList);
        notifyDataSetChanged();
    }

    public void clearSelection() {
        selectedStudents.clear();
        notifyDataSetChanged();
        if (listener != null) {
            listener.onStudentSelected(0);
        }
    }

    public List<UserModel> getSelectedStudents() {
        return selectedStudents;
    }

    static class StudentViewHolder extends RecyclerView.ViewHolder {
        TextView nameTextView, enrollmentTextView;
        CardView cardView;

        public StudentViewHolder(@NonNull View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.student_name);
            enrollmentTextView = itemView.findViewById(R.id.student_enrollment);
            cardView = (CardView) itemView;
        }
    }

    public interface OnStudentSelectedListener {
        void onStudentSelected(int selectedCount);
    }
}