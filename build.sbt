ThisBuild / scalaVersion      := "3.10.1"
ThisBuild / organization      := "it.unibo.pps"
ThisBuild / semanticdbEnabled := true

val munitVersion   = "1.3.6"
val upickleVersion = "4.4.3"
val laminarVersion = "17.2.1"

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
  .settings(
    name                                  := "mini-balatro-core",
    libraryDependencies += "com.lihaoyi" %%% "upickle" % upickleVersion
  )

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
    name                                := "mini-balatro-js",
    scalaJSUseMainModuleInitializer     := true,
    libraryDependencies += "com.raquo" %%% "laminar" % laminarVersion,
    // tests and `run` use a fake DOM from the jsdom npm package (npm ci)
    jsEnv := new org.scalajs.jsenv.jsdomnodejs.JSDOMNodeJSEnv()
  )

addCommandAlias("fmtCheck", "scalafmtCheckAll; scalafmtSbtCheck")
addCommandAlias("lint", "scalafixAll --check")
addCommandAlias("coverageJvm", "coverage; coreJVM/test; jvmApp/test; coverageAggregate")
