package ua.rental.loader;
import java.util.List;
public record LoadResult(int recordsRead,int recordsAdded,List<RejectedRecord> rejected) {
 public LoadResult { rejected=List.copyOf(rejected); }
 public int recordsRejected(){return (int) rejected.stream().map(RejectedRecord::recordNumber).distinct().count();}
}
