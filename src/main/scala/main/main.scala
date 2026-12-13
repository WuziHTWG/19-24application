package main

// import packages from src/main/scala/classes
import classes.*
import utility.*, parsing.*, sql.SqlRepository
import utility.Utility.round

@main def main: Unit =

    val db = new SqlRepository("jdbc:sqlite:data/lego.db") // !!DO NOT TOUCH!!
    val setsInput = os.pwd / "data" / "lego-sets.csv"
    val output = os.pwd / "data" / "lego-sets.json"

    // Data Base Creation, Takes 5 to 20 min
    // db.categoriesImp(Csv.read(setsInput).get)

    Exception.tryTo(Csv.read(setsInput).get) { categories =>
        Exception.finalTryTo(Json.write(categories, output).get) { _ =>
            s"${categories.map(_.sets.size).sum} Sets nach ${output.last} geschrieben"
        }
    }

    /*Csv.read(setsInput).fold(
        readException => new exception.CsvReadFailed(setsInput, s"First Step failed: ${readException.getMessage}"),
        list => list.map(category => db.addCategory(category))
     */
    // println(db.sets.map(f => round(f.pieces.map(p => (p.count * p.piece.price.get)).sum)))
    println(db.getCategoryNames)
    // println(db.getCategoryNames.map(f => db.getSetsOfCategory(f).map(f => f.number).map(f => db.getPieceOfSet(f))).flatten.flatten)
    println(db.pieces.length)

    Exception.tryTo {
        /*  sorting methods can be used here, default: "db.sets.map { set => ... }"
            sortName(SortDirection.Alphabet/Reverse)
            sortPieces(SortDirection.HighToLow/LowToHigh)
            sortPrice(SortDirection.HighToLow/LowToHigh)
         */
        db.sortPieces(SortDirection.LowToHigh).map { set =>
            val pieceCount = set.pieces.map(_.count).sum
            val pricePerSet = round(set.pieces.map(p => p.count * p.piece.price.get).sum)
            ((set.name, pieceCount), pricePerSet)
        }
    } { completeSet =>
        val nameWidth = completeSet.map(_._1._1.length).maxOption.getOrElse(0)
        val countWidth = completeSet.map(_._1._2.toString.length).maxOption.getOrElse(0)
        completeSet
            .map { case ((setName, countPieces), price) =>
                val count = countPieces.toString
                val formattedPrice = f"$price%.2f"
                s"(name: \"${setName.padTo(nameWidth, ' ')}\", pieces: ${" " * (countWidth - count.length)}$count, price: $formattedPrice€)"
            }
            .foreach(println)
    }
