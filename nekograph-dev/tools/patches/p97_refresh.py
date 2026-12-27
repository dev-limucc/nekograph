"""Refresh on the page of the online contacts."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
C = 'TMessagesProj/src/main/java/org/telegram/ui/ContactsActivity.java'
F = 'org.nekograph.feature.people.ContactFilter'
x.sub(C, f'{F}.add(menu, sortItem, sort_button);', f'{F}.add(this, menu, sortItem, sort_button);')
x.sub(C, f"""                }} else if (id == {F}.FILTER) {{ // NEKO:OC3
                    listViewAdapter.nekoFilter.ask(ContactsActivity.this, simpleActionBar::setTitle, () -> listViewAdapter.setSortType(sortByName ? 1 : 2, true));
                }} else if (id == sort_button) {{
                    toggleSort();
                }}
""", """                } else if (id == sort_button) {
                    toggleSort();
                } else listViewAdapter.nekoFilter.click(ContactsActivity.this, id, simpleActionBar::setTitle, () -> listViewAdapter.setSortType(sortByName ? 1 : 2, true)); // NEKO:OC3
""")
x.finish()
