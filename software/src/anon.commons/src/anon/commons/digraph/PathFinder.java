package anon.commons.digraph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 
 * @param <N>
 * @param <E>
 * @param <G>
 */
public class PathFinder
<N extends Node, E extends Edge<N>, G extends Digraph<N,E>> {
	
	private G g;
	
	private N tgt;
	
	private List<E> path;
	
	private Set<N> visitedNodes;
	
	@SuppressWarnings("unused")
	private PathFinder(){}
	
	public PathFinder(G g) {
		assert g != null;
		
		this.g = g;
	}
	
	public List<E> findPath(N src, N tgt) {
		assert src != null;
		assert tgt != null;
		assert src.getGraphInstance() != null;
		assert src.getGraphInstance() == tgt.getGraphInstance();
		
		this.tgt = tgt;
		
		this.visitedNodes = new HashSet<N>();
		
		path = new ArrayList<E>();
		
		if (visitNode(src)) {
			Collections.reverse(path);
			return path;
		} else
			return null;
	}
	
	private boolean visitNode(N n) {
		visitedNodes.add(n);
		
		if (n == tgt)
			return true;
		
		for (E e : g.getOutgoingEdgesFrom(n)) {
			if (!visitedNodes.contains(e.tgt)) {
				if (visitNode(e.tgt)) {
					path.add(e);
					return true;
				}
			}
		}
		
		return false;
	}
	
}
