/*
 *  Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
 *  SPDX-License-Identifier: Apache-2.0
 */

import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import org.htmlunit.html.HtmlPage;
import org.junit.Rule;
import org.junit.Test;
import org.jvnet.hudson.test.JenkinsRule;
import software.amazon.awssdk.services.codebuild.model.BuildPhase;
import software.amazon.awssdk.services.codebuild.model.PhaseContext;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;

public class CodeBuildActionRenderTest {

    @Rule
    public JenkinsRule rule = new JenkinsRule();

    @Test
    public void phaseTableRendersSdkV2PhaseFields() throws Exception {
        FreeStyleProject project = rule.createFreeStyleProject();
        FreeStyleBuild build = rule.buildAndAssertSuccess(project);

        CodeBuildAction action = new CodeBuildAction(build);
        action.setBuildId("proj:11111111-2222-3333-4444-555555555555");
        action.setPhases(new ArrayList<>(Arrays.asList(
                BuildPhase.builder()
                        .phaseType("SUBMITTED")
                        .phaseStatus("SUCCEEDED")
                        .startTime(Instant.parse("2026-09-18T16:24:00Z"))
                        .durationInSeconds(7L)
                        .build(),
                BuildPhase.builder()
                        .phaseType("COMPLETED")
                        .startTime(Instant.parse("2026-09-18T16:24:37Z"))
                        .build())));
        build.addAction(action);

        String html = rule.createWebClient()
                .getPage(build, action.getUrlName())
                .getWebResponse().getContentAsString();

        assertThat(html, containsString("SUBMITTED"));
        assertThat(html, containsString("SUCCEEDED"));
        assertThat(html, containsString("7 seconds"));
    }

    @Test
    public void dashboardRendersWithoutInlineScripts() throws Exception {
        FreeStyleProject project = rule.createFreeStyleProject();
        FreeStyleBuild build = rule.buildAndAssertSuccess(project);

        CodeBuildAction action = new CodeBuildAction(build);
        action.setBuildId("proj:11111111-2222-3333-4444-555555555555");
        action.setCurrentStatus("SUCCEEDED");
        action.setJenkinsBuildSucceeds(Boolean.TRUE);
        action.setCodeBuildDashboardURL("https://console.aws.amazon.com/codesuite/codebuild/projects/proj");
        action.setSourceType("GITHUB");
        action.setSourceLocation("https://github.com/example/repo");
        action.setSourceVersion("main");
        action.setGitCloneDepth("1");
        action.setReportBuildStatus("true");
        action.setS3ArtifactURL("https://s3.example.com/artifacts.zip");
        action.setS3BucketName("my-bucket");
        action.setS3LogsURL("https://s3.example.com/logs");
        action.setCloudWatchLogsURL("https://console.aws.amazon.com/cloudwatch/logs");
        action.setPhases(new ArrayList<>(Arrays.asList(
                BuildPhase.builder()
                        .phaseType("BUILD")
                        .phaseStatus("FAILED")
                        .startTime(Instant.parse("2026-09-18T16:24:00Z"))
                        .durationInSeconds(5L)
                        .contexts(PhaseContext.builder()
                                .statusCode("COMMAND_EXECUTION_ERROR")
                                .message("exit code 1")
                                .build())
                        .build())));
        build.addAction(action);

        HtmlPage page = rule.createWebClient().getPage(build, action.getUrlName());
        assertThat(page.querySelectorAll("#main-panel script"), is(empty()));

        String html = page.getWebResponse().getContentAsString();
        assertThat(html, containsString("Current Build Status:"));
        assertThat(html, containsString("AWS CodeBuild Console"));
        assertThat(html, containsString("Source Location"));
        assertThat(html, containsString("Source Version"));
        assertThat(html, containsString("Report Build Status"));
        assertThat(html, containsString("Error in phase BUILD: exit code 1"));
        assertThat(html, containsString("Build Artifacts"));
        assertThat(html, containsString("S3 logs"));
        assertThat(html, containsString("CloudWatch Logs"));
    }
}
