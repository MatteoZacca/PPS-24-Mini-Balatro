module.exports = {
    branches: ["main"],
    plugins: [
        [
            "@semantic-release/commit-analyzer",
            {
                preset: "conventionalcommits",
                releaseRules: [
                    { type: "feat", release: "minor" },
                    { type: "fix", release: "patch" },
                    { type: "perf", release: "patch" },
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
                    { path: "dist/mini-balatro-report-*.pdf", label: "Project Report (PDF)" }
                ]
            }
        ]
    ]
};