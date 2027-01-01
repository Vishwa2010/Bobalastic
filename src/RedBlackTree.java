import java.util.ArrayList;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Stack;

/**
 * A red-black tree: a binary search tree that repaints and rotates nodes after every insert and
 * remove so it can never lean to one side. Insert, remove, search and "smallest" are all O(log n).
 * Walking it with a for-each loop visits the keys from smallest to largest (compareTo order).
 *
 * The rules that keep it balanced:
 *   1. every node is red or black, and the root is black
 *   2. a red node never has a red child
 *   3. every path from a node down to an empty spot passes the same number of black nodes
 * Duplicates (compareTo == 0) are not stored.
 */
public class RedBlackTree<T extends Comparable<T>> implements Iterable<T> {

    private class Node {
        T key;
        Node left;
        Node right;
        Node parent;
        boolean red;

        Node(T key) {
            this.key = key;
        }
    }

    private final Node nil = new Node(null);   // one shared black "empty" node stands in for every missing child
    private Node root = nil;
    private int size;

    public RedBlackTree() {
        nil.left = nil;
        nil.right = nil;
        nil.parent = nil;
        nil.red = false;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        root = nil;
        size = 0;
    }

    /** The smallest key (the order that should be made next), or null if the tree is empty. */
    public T first() {
        if (root == nil) return null;
        return minimum(root).key;
    }

    public boolean contains(T key) {
        return find(key) != nil;
    }

    /** Adds a key. Returns false (and changes nothing) if an equal key is already there. */
    public boolean insert(T key) {
        Node parent = nil;
        Node current = root;
        while (current != nil) {
            parent = current;
            int result = key.compareTo(current.key);
            if (result == 0) return false;
            current = result < 0 ? current.left : current.right;
        }
        Node added = new Node(key);
        added.parent = parent;
        added.left = nil;
        added.right = nil;
        added.red = true;                       // new nodes start red, which can only break rule 2
        if (parent == nil) root = added;
        else if (key.compareTo(parent.key) < 0) parent.left = added;
        else parent.right = added;
        size++;
        fixAfterInsert(added);
        return true;
    }

    /** Removes the key that compares equal to this one. Returns false if it isn't in the tree. */
    public boolean remove(T key) {
        Node target = find(key);
        if (target == nil) return false;

        Node movedUp;                           // the node that takes the removed spot
        Node spliced = target;                  // the node whose color decides if the tree needs fixing
        boolean splicedWasRed = spliced.red;
        if (target.left == nil) {
            movedUp = target.right;
            replace(target, target.right);
        } else if (target.right == nil) {
            movedUp = target.left;
            replace(target, target.left);
        } else {
            spliced = minimum(target.right);    // the next larger key takes the removed key's place
            splicedWasRed = spliced.red;
            movedUp = spliced.right;
            if (spliced.parent == target) {
                movedUp.parent = spliced;
            } else {
                replace(spliced, spliced.right);
                spliced.right = target.right;
                spliced.right.parent = spliced;
            }
            replace(target, spliced);
            spliced.left = target.left;
            spliced.left.parent = spliced;
            spliced.red = target.red;
        }
        size--;
        if (!splicedWasRed) fixAfterRemove(movedUp);   // losing a black node breaks rule 3
        return true;
    }

    /** Every key from smallest to largest. */
    public ArrayList<T> toList() {
        ArrayList<T> list = new ArrayList<T>();
        for (T key : this) list.add(key);
        return list;
    }

    /** In-order walk without recursion: a Stack remembers the nodes we still have to come back to. */
    @Override
    public Iterator<T> iterator() {
        final Stack<Node> pending = new Stack<Node>();
        Node walk = root;
        while (walk != nil) {
            pending.push(walk);
            walk = walk.left;
        }
        return new Iterator<T>() {
            @Override
            public boolean hasNext() {
                return !pending.isEmpty();
            }

            @Override
            public T next() {
                if (pending.isEmpty()) throw new NoSuchElementException();
                Node node = pending.pop();
                Node down = node.right;
                while (down != nil) {
                    pending.push(down);
                    down = down.left;
                }
                return node.key;
            }
        };
    }

    // ---- searching ----

    private Node find(T key) {
        Node current = root;
        while (current != nil) {
            int result = key.compareTo(current.key);
            if (result == 0) return current;
            current = result < 0 ? current.left : current.right;
        }
        return nil;
    }

    private Node minimum(Node start) {
        while (start.left != nil) start = start.left;
        return start;
    }

    // ---- rotations: change the shape without changing the order ----

    private void rotateLeft(Node x) {
        Node y = x.right;
        x.right = y.left;
        if (y.left != nil) y.left.parent = x;
        y.parent = x.parent;
        if (x.parent == nil) root = y;
        else if (x == x.parent.left) x.parent.left = y;
        else x.parent.right = y;
        y.left = x;
        x.parent = y;
    }

    private void rotateRight(Node x) {
        Node y = x.left;
        x.left = y.right;
        if (y.right != nil) y.right.parent = x;
        y.parent = x.parent;
        if (x.parent == nil) root = y;
        else if (x == x.parent.right) x.parent.right = y;
        else x.parent.left = y;
        y.right = x;
        x.parent = y;
    }

    /** Puts node 'with' where node 'old' was hanging from its parent. */
    private void replace(Node old, Node with) {
        if (old.parent == nil) root = with;
        else if (old == old.parent.left) old.parent.left = with;
        else old.parent.right = with;
        with.parent = old.parent;
    }

    // ---- repairing the rules ----

    private void fixAfterInsert(Node node) {
        while (node.parent.red) {               // a red parent with a red child breaks rule 2
            Node grand = node.parent.parent;
            if (node.parent == grand.left) {
                Node uncle = grand.right;
                if (uncle.red) {                // red uncle: recolor and move the problem up
                    node.parent.red = false;
                    uncle.red = false;
                    grand.red = true;
                    node = grand;
                } else {
                    if (node == node.parent.right) {   // bent shape: straighten it first
                        node = node.parent;
                        rotateLeft(node);
                    }
                    node.parent.red = false;
                    node.parent.parent.red = true;
                    rotateRight(node.parent.parent);
                }
            } else {                            // mirror image
                Node uncle = grand.left;
                if (uncle.red) {
                    node.parent.red = false;
                    uncle.red = false;
                    grand.red = true;
                    node = grand;
                } else {
                    if (node == node.parent.left) {
                        node = node.parent;
                        rotateRight(node);
                    }
                    node.parent.red = false;
                    node.parent.parent.red = true;
                    rotateLeft(node.parent.parent);
                }
            }
        }
        root.red = false;
    }

    private void fixAfterRemove(Node node) {
        while (node != root && !node.red) {     // 'node' carries an extra black that has to be placed
            if (node == node.parent.left) {
                Node sibling = node.parent.right;
                if (sibling.red) {
                    sibling.red = false;
                    node.parent.red = true;
                    rotateLeft(node.parent);
                    sibling = node.parent.right;
                }
                if (!sibling.left.red && !sibling.right.red) {
                    sibling.red = true;
                    node = node.parent;
                } else {
                    if (!sibling.right.red) {
                        sibling.left.red = false;
                        sibling.red = true;
                        rotateRight(sibling);
                        sibling = node.parent.right;
                    }
                    sibling.red = node.parent.red;
                    node.parent.red = false;
                    sibling.right.red = false;
                    rotateLeft(node.parent);
                    node = root;
                }
            } else {                            // mirror image
                Node sibling = node.parent.left;
                if (sibling.red) {
                    sibling.red = false;
                    node.parent.red = true;
                    rotateRight(node.parent);
                    sibling = node.parent.left;
                }
                if (!sibling.left.red && !sibling.right.red) {
                    sibling.red = true;
                    node = node.parent;
                } else {
                    if (!sibling.left.red) {
                        sibling.right.red = false;
                        sibling.red = true;
                        rotateLeft(sibling);
                        sibling = node.parent.left;
                    }
                    sibling.red = node.parent.red;
                    node.parent.red = false;
                    sibling.left.red = false;
                    rotateRight(node.parent);
                    node = root;
                }
            }
        }
        node.red = false;
    }

    // ---- self-check, used by the tests ----

    /** How many levels the tree has. A balanced tree of n keys is never taller than 2 x log2(n + 1). */
    public int height() {
        return height(root);
    }

    private int height(Node node) {
        if (node == nil) return 0;
        return 1 + Math.max(height(node.left), height(node.right));
    }

    /** Checks every rule. Returns null when the tree is valid, otherwise a sentence saying what is wrong. */
    public String validate() {
        if (root.red) return "the root is red";
        if (nil.red) return "the empty node is red";
        if (root != nil && root.parent != nil) return "the root has a parent";
        int[] count = new int[1];
        String problem = check(root, null, null, count);
        if (problem != null) return problem;
        if (count[0] != size) return "size says " + size + " but the tree holds " + count[0];
        return null;
    }

    /** Returns a problem description, or null. Black height is checked by comparing both sides. */
    private String check(Node node, T low, T high, int[] count) {
        if (node == nil) return null;
        count[0]++;
        if (low != null && node.key.compareTo(low) <= 0) return "keys are out of order near " + node.key;
        if (high != null && node.key.compareTo(high) >= 0) return "keys are out of order near " + node.key;
        if (node.left != nil && node.left.parent != node) return "a left parent link is wrong near " + node.key;
        if (node.right != nil && node.right.parent != node) return "a right parent link is wrong near " + node.key;
        if (node.red && (node.left.red || node.right.red)) return "a red node has a red child near " + node.key;
        if (blackHeight(node.left) != blackHeight(node.right)) return "black counts differ below " + node.key;
        String problem = check(node.left, low, node.key, count);
        if (problem != null) return problem;
        return check(node.right, node.key, high, count);
    }

    private int blackHeight(Node node) {
        if (node == nil) return 1;
        return blackHeight(node.left) + (node.red ? 0 : 1);
    }
}
