ThisBuild / scalaVersion      := "3.10.1"
ThisBuild / organization      := "it.unibo.pps"
ThisBuild / semanticdbEnabled := true

val munitVersion = "1.3.6"

val commonSettings = Seq(
  scalacOptions ++= Seq("-deprecation", "-feature", "-unchecked", "-Wunused:all", "-Werror"),
  libraryDependencies += "org.scalameta" %%% "munit" % munitVersion % Test
)

lazy val root = project
  .in(file("."))
  .aggregate(core.jvm, core.js, jvmApp, jsApp)
  .settings(
    name           := "mini-balatro",
    publish / skip := true
  )

// domain + application, shared by both platforms
lazy val core = crossProject(JVMPlatform, JSPlatform)
  .crossType(CrossType.Full)
  .in(file("modules/core"))
  .settings(commonSettings)
  .settings(name := "mini-balatro-core")

lazy val jvmApp = project
  .in(file("modules/jvm-app"))
  .dependsOn(core.jvm)
  .settings(commonSettings)
  .settings(
    name                       := "mini-balatro-jvm",
    Compile / mainClass        := Some("minibalatro.jvm.JvmMain"),
    assembly / assemblyJarName := "mini-balatro.jar"
  )

lazy val jsApp = project
  .in(file("modules/js-app"))
  .enablePlugins(ScalaJSPlugin)
  .dependsOn(core.js)
  .settings(commonSettings)
  .settings(
    name                            := "mini-balatro-js",
    scalaJSUseMainModuleInitializer := true
  )

addCommandAlias("fmtCheck", "scalafmtCheckAll; scalafmtSbtCheck")
addCommandAlias("lint", "scalafixAll --check")
addCommandAlias("coverageJvm", "coverage; coreJVM/test; jvmApp/test; coverageAggregate")
