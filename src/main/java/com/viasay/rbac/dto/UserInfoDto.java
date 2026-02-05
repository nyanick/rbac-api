package com.viasay.rbac.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserInfoDto {
    private String sub;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private String organizationId;
    private List<String> roles;
}
