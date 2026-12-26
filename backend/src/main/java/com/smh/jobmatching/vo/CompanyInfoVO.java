package com.smh.jobmatching.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CompanyInfoVO {

    private Long id;
    private String companyName;
    private String companyShortName;
    private String industry;
    private String companySize;
    private String city;
    private String address;
    private String website;
    private String description;
}
