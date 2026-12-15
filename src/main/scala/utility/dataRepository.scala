package utility

import classes.{LegoPiece, LegoSet, Category}

enum SortDirection:
    case HighToLow, LowToHigh
    case Alphabet, Reverse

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

    // sorting methods for "List[LegoSet]"
    def sortName(direction: SortDirection = SortDirection.Alphabet): List[LegoSet] =
        val sorted = sets.sortBy(_.name)
        if direction == SortDirection.Alphabet then sorted else sorted.reverse

    def sortPieces(direction: SortDirection = SortDirection.HighToLow): List[LegoSet] =
        val sorted = sets.sortBy(set => set.pieces.map(_.count).sum)
        if direction == SortDirection.HighToLow then sorted.reverse else sorted

    def sortPrice(direction: SortDirection = SortDirection.HighToLow): List[LegoSet] =
        def totalPrice(set: LegoSet): Option[Double] =
            set.pieces.foldLeft(Option(0.0)) { (total, pieceCount) =>
                for
                    currentTotal <- total
                    piecePrice <- pieceCount.piece.price
                yield currentTotal + pieceCount.count * piecePrice
            }

        sets.sortBy { set =>
            totalPrice(set) match
                case Some(price) => (0, if direction == SortDirection.HighToLow then -price else price)
                case None        => (1, 0.0)
        }
