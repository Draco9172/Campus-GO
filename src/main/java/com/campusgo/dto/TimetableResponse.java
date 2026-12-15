package com.campusgo.dto;

import java.util.List;

public class TimetableResponse {

    private Long id;
    private String department;
    private Integer semester;
    private String section;
    private String academicYear;
    private List<TimetableEntryRequest> entries;

    public TimetableResponse() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public Integer getSemester() {
        return semester;
    }

    public void setSemester(Integer semester) {
        this.semester = semester;
    }

    public String getSection() {
        return section;
    }

    public void setSection(String section) {
        this.section = section;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(String academicYear) {
        this.academicYear = academicYear;
    }

    public List<TimetableEntryRequest> getEntries() {
        return entries;
    }

    public void setEntries(List<TimetableEntryRequest> entries) {
        this.entries = entries;
    }
}