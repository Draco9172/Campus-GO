
package com.campusgo.dto;

public class StudentProfileResponse {

    private String usn;
    private String name;
    private String email;

    public StudentProfileResponse(
            String usn,
            String name,
            String email
    ) {
        this.usn = usn;
        this.name = name;
        this.email = email;
    }

    public String getUsn() {
        return usn;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }
}
