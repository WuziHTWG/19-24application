package utility.parsing

// import packages
import classes.*
import utility.Exception

// import library
import upickle.default.*

// import util
import scala.util.{Failure, Success, Try}

object Json:
    def write(categories: List[Category], file: os.Path): Try[Unit] =
        Try(os.write.over(file, upickle.default.write(categories, indent = 2), createFolders = true))
            .recoverWith { case writeError =>
                Failure(new Exception.JsonWriteFailed(file, writeError.getMessage))
            }

    def read(file: os.Path): Try[List[Category]] =
        Try(upickle.default.read[List[Category]](os.read(file)))
            .recoverWith { case readError =>
                Failure(new Exception.JsonReadFailed(file, readError.getMessage))
            }

    def sort(): List[Category] = ??? // sort Json-file for some reason
