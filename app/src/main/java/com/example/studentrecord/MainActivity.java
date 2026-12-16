package com.example.studentrecord;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private static final String ALL_DEPARTMENTS = "All Departments";

    private RecyclerView recyclerView;
    private StudentAdapter adapter;
    private List<Student> allStudents;
    private List<Student> displayedStudents;
    private DatabaseHelper dbHelper;
    private TextView tvTotalStudents;
    private EditText etSearch;
    private Spinner spinnerDepartmentFilter;
    private ArrayAdapter<String> departmentAdapter;
    private List<String> departmentOptions;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        EditText etName = findViewById(R.id.etName);
        EditText etRollNo = findViewById(R.id.etRollNo);
        EditText etDepartment = findViewById(R.id.etDepartment);
        Button btnAdd = findViewById(R.id.btnAddStudent);
        Button btnClear = findViewById(R.id.btnClearFields);
        tvTotalStudents = findViewById(R.id.tvTotalStudents);
        etSearch = findViewById(R.id.etSearch);
        spinnerDepartmentFilter = findViewById(R.id.spinnerDepartmentFilter);

        dbHelper = new DatabaseHelper(this);
        allStudents = dbHelper.getAllStudents();
        displayedStudents = new ArrayList<>(allStudents);

        setupDepartmentSpinner();

        recyclerView = findViewById(R.id.recyclerViewStudents);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new StudentAdapter(displayedStudents, new StudentAdapter.OnStudentActionListener() {
            @Override
            public void onItemClick(Student student) {
                showStudentDetailsDialog(student);
            }

            @Override
            public void onEditClick(int position, Student student) {
                showEditDialog(position, student);
            }

            @Override
            public void onDeleteClick(int position, Student student) {
                showDeleteDialog(position, student);
            }
        });

        recyclerView.setAdapter(adapter);
        updateCountLabel();

        btnClear.setOnClickListener(v -> {
            etName.setText("");
            etRollNo.setText("");
            etDepartment.setText("");
            etName.requestFocus();
            Toast.makeText(this, "Fields clear ho gayin", Toast.LENGTH_SHORT).show();
        });

        btnAdd.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String rollNo = etRollNo.getText().toString().trim();
            String dept = etDepartment.getText().toString().trim();

            if (name.isEmpty() || rollNo.isEmpty() || dept.isEmpty()) {
                Toast.makeText(this, "Tamam fields fill karein", Toast.LENGTH_SHORT).show();
                return;
            }

            if (dbHelper.isRollNoExists(rollNo)) {
                Toast.makeText(this, "Yeh Roll No pehle se mojood hai", Toast.LENGTH_SHORT).show();
                return;
            }

            Student newStudent = new Student(name, rollNo, dept);
            long insertedId = dbHelper.insertStudent(newStudent);

            if (insertedId != -1) {
                newStudent.setId((int) insertedId);
                allStudents.add(0, newStudent);
                refreshDepartmentOptions(dept);
                applyFilters();
                updateCountLabel();

                etName.setText("");
                etRollNo.setText("");
                etDepartment.setText("");
                Toast.makeText(this, "Record save ho gaya", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Record save karne mein masla aaya", Toast.LENGTH_SHORT).show();
            }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        spinnerDepartmentFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupDepartmentSpinner() {
        Set<String> uniqueDepts = new LinkedHashSet<>();
        uniqueDepts.add(ALL_DEPARTMENTS);
        for (Student s : allStudents) {
            if (s.getDepartment() != null && !s.getDepartment().trim().isEmpty()) {
                uniqueDepts.add(s.getDepartment().trim());
            }
        }
        departmentOptions = new ArrayList<>(uniqueDepts);
        departmentAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                departmentOptions
        );
        departmentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDepartmentFilter.setAdapter(departmentAdapter);
    }

    private void refreshDepartmentOptions(String newDept) {
        String cleanDept = newDept.trim();
        if (!cleanDept.isEmpty() && !departmentOptions.contains(cleanDept)) {
            departmentOptions.add(cleanDept);
            departmentAdapter.notifyDataSetChanged();
        }
    }

    private void applyFilters() {
        String searchText = etSearch.getText().toString().trim().toLowerCase();
        String selectedDept = spinnerDepartmentFilter.getSelectedItem() != null
                ? spinnerDepartmentFilter.getSelectedItem().toString()
                : ALL_DEPARTMENTS;

        displayedStudents.clear();

        for (Student s : allStudents) {
            boolean matchesDept = ALL_DEPARTMENTS.equals(selectedDept)
                    || (s.getDepartment() != null && s.getDepartment().trim().equalsIgnoreCase(selectedDept));

            boolean matchesQuery = searchText.isEmpty()
                    || (s.getName() != null && s.getName().toLowerCase().contains(searchText))
                    || (s.getRollNo() != null && s.getRollNo().toLowerCase().contains(searchText));

            if (matchesDept && matchesQuery) {
                displayedStudents.add(s);
            }
        }

        adapter.notifyDataSetChanged();
        updateCountLabel();
    }

    private void updateCountLabel() {
        tvTotalStudents.setText("Showing: " + displayedStudents.size() + " / Total: " + allStudents.size());
    }

    private void showStudentDetailsDialog(Student student) {
        String details = "ID: " + student.getId()
                + "\nName: " + student.getName()
                + "\nRoll No: " + student.getRollNo()
                + "\nDepartment: " + student.getDepartment();

        new AlertDialog.Builder(this)
                .setTitle("Student Details")
                .setMessage(details)
                .setPositiveButton("Close", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void showEditDialog(int position, Student student) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Edit Student Record");

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_student, null);
        EditText etEditName = dialogView.findViewById(R.id.etEditName);
        EditText etEditRollNo = dialogView.findViewById(R.id.etEditRollNo);
        EditText etEditDept = dialogView.findViewById(R.id.etEditDepartment);

        etEditName.setText(student.getName());
        etEditRollNo.setText(student.getRollNo());
        etEditDept.setText(student.getDepartment());

        builder.setView(dialogView);

        builder.setPositiveButton("Update", (dialog, which) -> {
            String newName = etEditName.getText().toString().trim();
            String newRollNo = etEditRollNo.getText().toString().trim();
            String newDept = etEditDept.getText().toString().trim();

            if (!newName.isEmpty() && !newRollNo.isEmpty() && !newDept.isEmpty()) {
                Student updatedStudent = new Student(student.getId(), newName, newRollNo, newDept);
                dbHelper.updateStudent(updatedStudent);

                for (int i = 0; i < allStudents.size(); i++) {
                    if (allStudents.get(i).getId() == updatedStudent.getId()) {
                        allStudents.set(i, updatedStudent);
                        break;
                    }
                }

                refreshDepartmentOptions(newDept);
                applyFilters();
                Toast.makeText(this, "Record update ho gaya", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Koi field khali na chhoren", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void showDeleteDialog(int position, Student student) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Record")
                .setMessage(student.getName() + " ka record delete karna chahti hain?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteStudent(student.getId());

                    for (int i = 0; i < allStudents.size(); i++) {
                        if (allStudents.get(i).getId() == student.getId()) {
                            allStudents.remove(i);
                            break;
                        }
                    }

                    applyFilters();
                    Toast.makeText(this, "Record delete ho gaya", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }
}
