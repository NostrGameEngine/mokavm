/*
 *  Copyright 2023 Alexey Andreev.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package org.teavm.buildutil;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.credentials.PasswordCredentials;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.publish.PublishingExtension;
import org.gradle.api.publish.maven.MavenPublication;
import org.gradle.api.publish.maven.plugins.MavenPublishPlugin;
import org.gradle.api.publish.plugins.PublishingPlugin;
import org.gradle.api.tasks.javadoc.Javadoc;
import org.gradle.jvm.tasks.Jar;
import org.gradle.external.javadoc.CoreJavadocOptions;
import org.gradle.plugins.signing.SigningExtension;
import org.gradle.plugins.signing.SigningPlugin;

public abstract class PublishTeaVMPlugin implements Plugin<Project> {
    private static final String EXTENSION_NAME = "teavmPublish";

    @Override
    public void apply(Project target) {
        target.getPlugins().apply(PublishingPlugin.class);
        target.getPlugins().apply(MavenPublishPlugin.class);

        var extension = new ExtensionImpl();
        target.getExtensions().add(PublishTeaVMExtension.class, EXTENSION_NAME, extension);

        target.afterEvaluate(p -> target.getExtensions().configure(PublishingExtension.class, publishing -> {
            var pluginMavenPublication = publishing.getPublications().findByName("pluginMaven");
            if (pluginMavenPublication == null) {
                publishing.publications(publications -> {
                    publications.create("java", MavenPublication.class, publication -> {
                        customizePublication(target, publication, extension, true);
                    });
                });
            } else {
                customizePublication(target, (MavenPublication) pluginMavenPublication, extension, false);
            }
            publishing.repositories(repositories -> {
                if (target.getProviders().gradleProperty("releaseCandidate").map(Boolean::parseBoolean)
                        .getOrElse(false)) {
                    repositories.maven(repository -> {
                        repository.setName("ngeStaging");
                        repository.setUrl("https://maven.ngengine.org/staging/");
                        repository.credentials(PasswordCredentials.class);
                    });
                    return;
                }
                var url = target.getProviders().gradleProperty("teavm.publish.url");
                if (url.isPresent()) {
                    repositories.maven(repository -> {
                        repository.setName("teavm");
                        repository.setUrl(url.get());
                        repository.getCredentials().setUsername(target.getProviders().gradleProperty(
                                "teavm.publish.username").get());
                        repository.getCredentials().setPassword(target.getProviders().gradleProperty(
                                "teavm.publish.password").get());
                    });
                }
                repositories.maven(repository -> {
                    repository.setName("centralSnapshots");
                    repository.setUrl("https://central.sonatype.com/repository/maven-snapshots/");
                    repository.getCredentials().setUsername(target.getProviders()
                            .environmentVariable("SONATYPE_USERNAME").getOrElse(""));
                    repository.getCredentials().setPassword(target.getProviders()
                            .environmentVariable("SONATYPE_PASSWORD").getOrElse(""));
                });
                repositories.maven(repository -> {
                    repository.setName("staging");
                    repository.setUrl(target.getRootProject().getLayout().getBuildDirectory()
                            .dir("staging-deploy"));
                });
            });

            var signingKey = target.getProviders().environmentVariable("GPG_PRIVATE_KEY")
                    .orElse(target.getProviders().gradleProperty("signingKey")).getOrNull();
            if (signingKey != null && !signingKey.isBlank()) {
                target.getPlugins().apply(SigningPlugin.class);
                var signingPassword = target.getProviders().environmentVariable("GPG_PASSPHRASE")
                        .orElse(target.getProviders().gradleProperty("signingPassword")).getOrElse("");
                target.getExtensions().configure(SigningExtension.class, signing -> {
                    signing.useInMemoryPgpKeys(signingKey, signingPassword);
                    signing.sign(publishing.getPublications());
                });
            }
        }));

        target.getExtensions().configure(JavaPluginExtension.class, ext -> {
            ext.withSourcesJar();
            ext.withJavadocJar();
        });
        var notices = target.getRootProject().files("LICENSE", "NOTICE");
        target.getTasks().withType(Jar.class, task -> task.from(notices, spec -> spec.into("META-INF")));

        target.getTasks().withType(Javadoc.class, task -> {
            var options = (CoreJavadocOptions) task.getOptions();
            options.addStringOption("Xdoclint:none", "-quiet");
        });
    }

    private void customizePublication(Project project, MavenPublication publication, ExtensionImpl extension,
            boolean includeComponent) {
        publication.setGroupId("org.ngengine");
        var artifactId = extension.getArtifactId() != null ? extension.getArtifactId() : publication.getArtifactId();
        publication.setArtifactId(artifactId.startsWith("mokavm-") ? artifactId
                : "mokavm-" + artifactId.replaceFirst("^teavm-", ""));
        if (includeComponent) {
            publication.from(project.getComponents().getByName("java"));
        }
        if (extension.packaging != null) {
            publication.getPom().setPackaging(extension.packaging);
        }
    }

    private static class ExtensionImpl implements PublishTeaVMExtension {
        private String artifactId;
        private String packaging;

        @Override
        public String getArtifactId() {
            return artifactId;
        }

        @Override
        public void setArtifactId(String artifactId) {
            this.artifactId = artifactId;
        }

        @Override
        public String getPackaging() {
            return packaging;
        }

        @Override
        public void setPackaging(String packaging) {
            this.packaging = packaging;
        }
    }
}
