import java.io.InputStream
import java.net.{HttpURLConnection, URI}
import java.nio.file.{Files, Paths, StandardCopyOption}
import org.apache.hadoop.fs.{FileSystem, Path}
import org.apache.spark.sql.SparkSession

object Main {
  val SourceUrl = "https://d37ci6vzurychx.cloudfront.net/trip-data/"
  val Bucket = "s3a://nyc-raw/"

  /** Ouvre un flux de téléchargement vers le fichier du site NYC TLC. */
  def ouvrirFlux(fichier: String): InputStream = {
    val conn = new URI(SourceUrl + fichier).toURL.openConnection().asInstanceOf[HttpURLConnection]
    conn.setRequestProperty("User-Agent", "Mozilla/5.0")
    conn.getInputStream
  }

  def main(args: Array[String]): Unit = {
    val mois = if (args.nonEmpty && !args(0).startsWith("--")) args(0) else "2024-01"
    val direct = args.contains("--direct")
    val fichier = s"yellow_tripdata_$mois.parquet"

    val spark = SparkSession.builder()
      .appName("Exo1")
      .master("local")
      .config("spark.hadoop.fs.s3a.access.key", "rustfsadmin")
      .config("spark.hadoop.fs.s3a.secret.key", "rustfsadmin")
      .config("spark.hadoop.fs.s3a.endpoint", "http://localhost:9000/")
      .config("spark.hadoop.fs.s3a.path.style.access", "true")
      .config("spark.hadoop.fs.s3a.connection.ssl.enable", "false")
      .config("spark.hadoop.fs.s3a.fast.upload.buffer", "bytebuffer")
      .getOrCreate()
    spark.sparkContext.setLogLevel("WARN")

    val fs = FileSystem.get(new URI(Bucket), spark.sparkContext.hadoopConfiguration)
    val destination = new Path(Bucket + fichier)

    if (direct) {
      // Q3 : du site NYC directement vers RustFS, sans passer par le disque
      val in = ouvrirFlux(fichier)
      val out = fs.create(destination, true)
      in.transferTo(out)
      in.close()
      out.close()
    } else {
      // Q1 : téléchargement dans data/raw (à la racine du projet)
      val local = Paths.get("../data/raw", fichier)
      Files.createDirectories(local.getParent)
      val in = ouvrirFlux(fichier)
      Files.copy(in, local, StandardCopyOption.REPLACE_EXISTING)
      in.close()
      println(s"Téléchargé en local : $local")
      // Q2 : envoi du fichier local vers RustFS
      val out = fs.create(destination, true)
      Files.copy(local, out)
      out.close()
    }

    // Vérification : Spark relit le fichier depuis RustFS
    val n = spark.read.parquet(destination.toString).count()
    println(s"OK : $destination contient $n courses")
    spark.stop()
  }
}
