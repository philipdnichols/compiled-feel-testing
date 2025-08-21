package org.example;

import org.drools.io.InputStreamResource;
import org.kie.api.io.Resource;
import org.kie.dmn.api.core.*;
import org.kie.dmn.core.compiler.DMNCompilerConfigurationImpl;
import org.kie.dmn.core.compiler.DMNCompilerImpl;
import org.kie.dmn.core.internal.utils.DMNRuntimeBuilder;
import org.kie.dmn.feel.parser.feel11.profiles.DoCompileFEELProfile;

import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        InputStream dmnInputStream = Main.class.getClassLoader().getResourceAsStream("ErrorCompiling.dmn");
        if (dmnInputStream == null) {
            throw new RuntimeException("Could not find dmn file.");
        }
        Resource dmnResource = new InputStreamResource(dmnInputStream);

        DMNRuntimeBuilder dmnRuntimeBuilder = DMNRuntimeBuilder.fromDefaults();

        DMNRuntime dmnRuntime = dmnRuntimeBuilder
            .buildConfigurationUsingCustomCompiler((DMNCompilerConfiguration dmnCompilerConfiguration) -> {
                DMNCompilerConfigurationImpl dmnCompilerConfigurationImpl = (DMNCompilerConfigurationImpl) dmnCompilerConfiguration;
                dmnCompilerConfigurationImpl.addFEELProfile(new DoCompileFEELProfile());

                return new DMNCompilerImpl(dmnCompilerConfigurationImpl);
            })
            .fromResources(List.of(dmnResource))
            .getOrElse(null);

        DMNContext dmnContext = dmnRuntime.newContext();

        populateDMNContext(dmnContext);

        DMNModel dmnModel = dmnRuntime.getModels().get(0);
        DMNResult result = dmnRuntime.evaluateDecisionService(dmnModel, dmnContext, "ProcessSlice");
        
        System.out.println("=== DMN Evaluation Results ===");
        result.getDecisionResults().forEach(decisionResult -> {
            System.out.println("Decision: " + decisionResult.getDecisionName() + 
                             " = " + decisionResult.getResult());
        });
        
        if (result.hasErrors()) {
            System.out.println("\n=== Errors ===");
            result.getMessages().forEach(System.out::println);
        }
    }

    public static void populateDMNContext(DMNContext dmnContext) {
        Map<String, Object> baseState = new HashMap<>();
        baseState.put("code", "MA");
        baseState.put("name", "Massachusetts");

        Map<String, Object> jobStatus = new HashMap<>();
        jobStatus.put("code", "ACTIVE");
        jobStatus.put("name", "Active");

        Map<String, Object> policyPeriod1 = new HashMap<>();
        policyPeriod1.put("sliceDate", "2024-06-01");
        policyPeriod1.put("jobStatus", jobStatus);
        policyPeriod1.put("id", "slice-001");
        policyPeriod1.put("baseState", baseState);

        Map<String, Object> policyPeriod2 = new HashMap<>();
        policyPeriod2.put("sliceDate", "2024-07-01");
        policyPeriod2.put("jobStatus", jobStatus);
        policyPeriod2.put("id", "slice-002");
        policyPeriod2.put("baseState", baseState);

        List<Map<String, Object>> slices = Arrays.asList(policyPeriod1, policyPeriod2);

        Map<String, Object> fullPolicyPeriod = new HashMap<>();
        fullPolicyPeriod.put("slices", slices);

        Map<String, Object> currentPeriod = new HashMap<>();
        currentPeriod.put("currentPeriod", fullPolicyPeriod);

        dmnContext.set("currentPeriod", fullPolicyPeriod);
    }
}