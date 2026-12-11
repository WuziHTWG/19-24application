package utility.parsing

// import packages
import classes.*
import utility.*

// import library
import upickle.default.*

// import util
import scala.util.{Failure, Success, Try}

object Json:
    def write(categories: List[Category], file: os.Path): Unit =
        os.write.over(file, upickle.default.write(categories, indent = 2), createFolders = true)

    def read(file: os.Path): Try[List[Category]] =
        Try(upickle.default.read[List[Category]](os.read(file)))

    def sort(): List[Category] = ??? // sort Json-file for some reason
