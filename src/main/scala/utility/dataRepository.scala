package utility

import classes.{LegoPiece, LegoSet, Category}

trait dataRepository:
    def categories: List[Category]
    def addCategory(category: Category): Unit
    def sets: List[LegoSet]
    def addSet(set: LegoSet, categoryId: Int): Unit
    def pieces: List[LegoPiece]
    def addPiece(piece: LegoPiece): Unit

    def category(category: String): Option[Category] = categories.find(_.category == category)
    def set(name: String): Option[LegoSet] = sets.find(_.name == name)
    def set(partNr: Int): Option[LegoPiece] = pieces.find(_.partNumber == partNr)

    def piecesPerSet: Map[String, Int] =
        sets.groupMapReduce(set => set.name)(set => set.pieces.map(_.count).sum)(_ + _)
