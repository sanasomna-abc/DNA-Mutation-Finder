import java.util.*;

/**
 * Project 5: Mutation Finder in Genome (Java)
 * Description: Given a reference DNA sequence and a query (mutated) DNA sequence, 
 * this program detects and reports substitutions, insertions, and deletions (indels).
 * It uses the Needleman-Wunsch algorithm for global alignment to accurately find indels.
 * * Usage:
 * Console input: first line is reference DNA, second line is query DNA.
 * * Compile & Run:
 * javac MutationFinder.java 
 * java MutationFinder
 */
public class MutationFinder {

    // Simple mutation report object
    static class Mutation {
        int pos; // 1-based position in reference sequence
        String type; // substitution, insertion, deletion
        String refBase; // Base in reference sequence ('-' if insertion)
        String queryBase; // Base in query sequence ('-' if deletion)

        Mutation(int pos, String type, String refBase, String queryBase){
            this.pos = pos; this.type = type; this.refBase = refBase; this.queryBase = queryBase;
        }

        /**
         * Returns a formatted string describing the mutation.
         */
        @Override
        public String toString(){
            switch(type){
                case "sub": 
                    return String.format("Position %d: Substitution (Reference '%s' -> Query '%s')", pos, refBase, queryBase);
                case "ins": 
                    // Insertion is reported *after* the base at (pos - 1)
                    return String.format("Position %d: Insertion in Query of base '%s'", pos, queryBase);
                case "del": 
                    return String.format("Position %d: Deletion in Query (Reference base '%s' is missing)", pos, refBase);
                default: 
                    return "Unknown mutation";
            }
        }
    }

    /**
     * Validates that the input string contains only valid DNA characters (A, T, G, C).
     * @param s The DNA string to validate.
     * @return true if valid, false otherwise.
     */
    private static boolean validDNA(String s){
        if (s == null || s.isEmpty()) return false;
        s = s.toUpperCase(Locale.ROOT);
        for(char c: s.toCharArray()) if("ATGC".indexOf(c) < 0) return false;
        return true;
    }

    /**
     * Finds mutations between two sequences using the Needleman-Wunsch global alignment algorithm.
     * @param ref The reference DNA sequence.
     * @param query The query (mutated) DNA sequence.
     * @return A list of detected mutations.
     */
    public static List<Mutation> findMutations(String ref, String query){
        ref = ref.toUpperCase(Locale.ROOT);
        query = query.toUpperCase(Locale.ROOT);
        List<Mutation> muts = new ArrayList<>();

        int m = ref.length(), n = query.length();
        // Dynamic Programming table
        int[][] dp = new int[m + 1][n + 1];
        
        // Scoring system
        int gap = -1, mismatch = -1, match = 1;
        
        // Initialization (gap penalty for first row and column)
        for(int i = 0; i <= m; i++) dp[i][0] = i * gap;
        for(int j = 0; j <= n; j++) dp[0][j] = j * gap;
        
        // Fill DP table
        for(int i = 1; i <= m; i++){
            for(int j = 1; j <= n; j++){
                int scoreDiag = dp[i-1][j-1] + (ref.charAt(i-1) == query.charAt(j-1) ? match : mismatch);
                int scoreUp = dp[i-1][j] + gap;    // Deletion (Gap in Query)
                int scoreLeft = dp[i][j-1] + gap;  // Insertion (Gap in Reference)
                dp[i][j] = Math.max(scoreDiag, Math.max(scoreUp, scoreLeft));
            }
        }
        
        // Traceback to reconstruct alignment and find mutations
        int i = m, j = n;
        StringBuilder refAlign = new StringBuilder();
        StringBuilder queryAlign = new StringBuilder();
        
        while(i > 0 || j > 0){
            if (i > 0 && j > 0) {
                // Diagonal move (match or substitution)
                int score = dp[i-1][j-1] + (ref.charAt(i-1) == query.charAt(j-1) ? match : mismatch);
                if (dp[i][j] == score) {
                    refAlign.append(ref.charAt(i-1));
                    queryAlign.append(query.charAt(j-1));
                    i--; j--;
                    continue;
                }
            }
            
            // Up move (Deletion in Query)
            if (i > 0 && dp[i][j] == dp[i-1][j] + gap) {
                refAlign.append(ref.charAt(i-1));
                queryAlign.append('-');
                i--;
                continue;
            }
            
            // Left move (Insertion in Query)
            if (j > 0 && dp[i][j] == dp[i][j-1] + gap) {
                refAlign.append('-');
                queryAlign.append(query.charAt(j-1));
                j--;
                continue;
            }
            
            // Fallback (Should ideally be covered by logic above, ensures termination)
            if (i > 0) { refAlign.append(ref.charAt(i-1)); queryAlign.append('-'); i--; }
            else if (j > 0) { refAlign.append('-'); queryAlign.append(query.charAt(j-1)); j--; }
        }
        
        refAlign.reverse(); 
        queryAlign.reverse();
        
        // Analyze aligned sequences to report mutations
        int refPos = 0; // Tracks 1-based position in the original reference sequence
        for(int k = 0; k < refAlign.length(); k++){
            char ar = refAlign.charAt(k);
            char aq = queryAlign.charAt(k);
            
            if (ar == aq) {
                // Match
                if(ar != '-') refPos++; 
                continue; 
            }
            
            if(ar != '-' && aq != '-'){
                // Substitution
                refPos++;
                muts.add(new Mutation(refPos, "sub", String.valueOf(ar), String.valueOf(aq)));
            } else if(ar != '-' && aq == '-'){
                // Deletion in query (gap in query, base in ref)
                refPos++;
                muts.add(new Mutation(refPos, "del", String.valueOf(ar), "-"));
            } else if(ar == '-' && aq != '-'){
                // Insertion in query (gap in ref, base in query)
                // Position is the base *after* the last matched reference base (refPos)
                muts.add(new Mutation(refPos + 1, "ins", "-", String.valueOf(aq)));
            }
        }
        return muts;
    }

    public static void main(String[] args){
        Scanner sc = new Scanner(System.in);
        System.out.println("=== DNA Mutation Finder ===");
        System.out.println("Enter reference DNA (A/T/G/C, e.g., ACTGACCTGA):");
        String ref = sc.nextLine().trim();
        System.out.println("Enter query DNA (A/T/G/C, e.g., ATCGACCTGGA):");
        String query = sc.nextLine().trim();

        if(!validDNA(ref) || !validDNA(query)){
            System.err.println("❌ Invalid DNA input. Only A, T, G, C allowed.");
            sc.close();
            System.exit(1);
        }

        List<Mutation> muts = findMutations(ref, query);
        
        System.out.println("\nReference: " + ref);
        System.out.println("Query:     " + query);
        System.out.println("\n--- Analysis ---");
        
        if(muts.isEmpty()) {
            System.out.println("No differences detected (identical sequences or no mutations found via alignment).");
        }
        else{
            System.out.println("Detected mutations (1-based position relative to Reference):");
            for(Mutation m: muts) System.out.println(m);
        }
        sc.close();
    }
}