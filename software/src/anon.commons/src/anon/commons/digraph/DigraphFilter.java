package anon.commons.digraph;

import java.util.HashSet;
import java.util.Set;

/**
 * 
 * @param <N>
 * @param <E>
 * @param <G>
 */
public class DigraphFilter
<N extends Node, E extends Edge<N>, G extends Digraph<N,E>>
{
	/**
	 * 
	 */
	private DigraphFilterListener<N,E> listener;
	
	/**
	 * 
	 */
	private G cleanGraph;
	
	/**
	 * 
	 */
	private Set<N> filteredNodes;
	
	/**
	 * 
	 */
	private DigraphVisitor<N,E> visitor;
	
	/**
	 * 
	 */
	private DigraphVisitorListener<N,E> visitorListener = new DigraphVisitorListener<N,E>() {
		
		@Override
		public void processNode(N n) {
			if (listener.shouldFilter(n)) {
				if (cleanGraph.getNodeById(n.id) != null)
					throw new IllegalStateException("Node was not filtered before");
				
				filteredNodes.add(n);
			} else if (cleanGraph.getNodeById(n.id) == null)
				cleanGraph.addNode(listener.getTransposedClone(cleanGraph, n));
		}

		@Override
		public void processEdge(E e) {
			if (!filteredNodes.contains(e.src) && !listener.shouldFilter(e)) {
				if (filteredNodes.contains(e.tgt))
					throw new IllegalStateException();

				N src = cleanGraph.getNodeById(e.src.id);
				N tgt = cleanGraph.getNodeById(e.tgt.id);

				if (tgt == null) {
					tgt = listener.getTransposedClone(cleanGraph, e.tgt);
					cleanGraph.addNode(tgt);
				}

				cleanGraph.addEdge(listener.getTransposedClone(e, src, tgt));
			}
		}

		@Override
		public boolean shouldFollow(E e) {
			return listener.shouldFollow(e);
		}
	};
	
	/**
	 * 
	 * @param g
	 * @param gclean
	 * @param listener
	 */
	public DigraphFilter(G g, G gclean, DigraphFilterListener<N,E> listener) {
		assert g != null;
		assert gclean != null;
		assert listener != null;
		
		if (gclean.getNumOfNodes() != 0)
			throw new IllegalArgumentException("Non-empty graph passed as argument");

		this.listener = listener;
		this.cleanGraph = gclean;
		this.filteredNodes = new HashSet<N>();
		
		visitor = new DigraphVisitor<N,E>(g, visitorListener);
	}
	
	/**
	 * 
	 * @param startingNode
	 */
	public void startFiltering(N startingNode) {
		assert startingNode != null;
		
		visitor.startVisit(startingNode);
	}
	
	/**
	 * 
	 * @return
	 */
	public G getFilteredGraph() {
		if (!visitor.hasExecuted())
			throw new IllegalStateException("Filter was not executed");
		
		return cleanGraph;
	}
}
