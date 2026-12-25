package com.smh.jobmatching.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CompanyInfoVO {

    private final Long id;
    private final String companyName;
    private final String companyShortName;
    private final String industry;
    private final String companySize;
    private final String city;
    private final String address;
    private final String website;
    private final String description;
}
