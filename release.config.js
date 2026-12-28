module.exports = {
    branches: [
        "main",
        // Cut beta pre-releases on develop until the Public API stabilizes at 1.0.0
        { name: "develop", prerelease: "beta"}
    ],
    plugins: [
        [
            "@semantic-release/commit-analyzer",
            {
                preset: "conventionalcommits",
                releaseRules: [
                    { type: "feat", release: "minor" },
                    { type: "fix", release: "patch" },
                    { type: "perf", release: "patch" },
                    // Map docs -> patch so report-only updates still publish a fresh PDF artifact
                    { type: "docs", release: "patch" }
                ]
            }
        ],
        [
            "@semantic-release/release-notes-generator",
            {
                preset: "conventionalcommits"
            }
        ],
        [
            "@semantic-release/exec",
            {
                prepareCmd: "./scripts/build-release.sh ${nextRelease.version}"
            }
        ],
        [
            "@semantic-release/github",
            {
                assets: [
                    { path: "dist/mini-balatro-*.jar", label: "Mini-Balatro Executable Fat JAR (JVM)" },
                    { path: "dist/mini-balatro-js-*.zip", label: "Mini-Balatro JS Bundle (Scala.js)" },
                    { path: "dist/mini-balatro-report-pps-*.pdf", label: "PPS Project Report (PDF)" },
                    { path: "dist/mini-balatro-report-spe-*.pdf", label: "SPE Project Report (PDF)" }
                ]
            }
        ]
    ]
};