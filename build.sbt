import scala.sys.process.{Process, ProcessLogger}
import scala.util.Try

def dvcsFallbackVersion(): String = {
  val silent    = ProcessLogger(_ => (), _ => ())
  val described = Try(
    Process(Seq("git", "describe", "--tags", "--long", "--abbrev=7")).!!(silent).trim
  ).toOption

  described match {
    case Some(raw) =>
      // Converts "v1.0.0-3-ga1b2c3d" -> SemVer "1.0.0-3+a1b2c3d" (or "1.0.0" if 0 commits ahead)
      raw.split("-") match {
        case Array(tag, "0", _)    => tag.stripPrefix("v")
        case Array(tag, cnt, hash) => s"${tag.stripPrefix("v")}-$cnt+${hash.stripPrefix("g")}"
        case _                     => "0.1.0-local"
      }

    case None =>
      // Fallback before the first Git tag exists (e.g., shallow clone or brand-new repo)
      val ts = Try(
        Process(Seq("git", "log", "-n1", "--date=format:%Y%m%dT%H%M%S", "--format=%cd"))
          .!!(silent)
          .trim
      ).getOrElse("local")
      s"0.1.0-$ts"
  }
}

ThisBuild / scalaVersion      := "3.10.1"
ThisBuild / organization      := "it.unibo.pps"
ThisBuild / version           := sys.env.getOrElse("RELEASE_VERSION", dvcsFallbackVersion())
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
    assembly / assemblyJarName := s"mini-balatro-${version.value}.jar"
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
